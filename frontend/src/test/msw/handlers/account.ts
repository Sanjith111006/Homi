import { http, HttpResponse } from 'msw';
import type { Household, Me, NotificationType } from '@/api/contract';
import { db, save, setSessionUserId, getSessionUserId, tokenFor, uid, nowIso, notify, type HouseholdRec, type UserRec, RULE_IDS, ingredientRef } from '../db';
import { BASE, body, guard, noContent, problem, requireMember, requireOwner, requireUser } from '../http';
import { RULES, STAPLE_IDS } from '../seed';

const ALL_TYPES: NotificationType[] = ['TASK_REMINDER', 'CHORE_DUE', 'CHORE_MISSED', 'EXPIRY_ALERT', 'LOW_STOCK', 'COOKING_REMINDER', 'MORNING_BRIEFING', 'HOUSEHOLD'];

function toMe(u: UserRec): Me {
  const hh = db.households.find((h) => h.id === u.householdId);
  return {
    id: u.id,
    name: u.name,
    email: u.email,
    briefingTime: u.briefingTime,
    household: hh ? { id: hh.id, name: hh.name, timezone: hh.timezone } : null,
    role: hh ? u.role : null,
    colourIndex: hh ? u.colourIndex : null,
  };
}

function toHousehold(hh: HouseholdRec, viewer: UserRec): Household {
  return {
    id: hh.id,
    name: hh.name,
    timezone: hh.timezone,
    dietaryPreference: hh.diet,
    preferredCuisines: hh.cuisines,
    inviteCode: viewer.role === 'OWNER' ? hh.inviteCode : undefined,
    members: db.users
      .filter((u) => u.householdId === hh.id)
      .sort((a, b) => a.joinedAt.localeCompare(b.joinedAt))
      .map((u) => ({ userId: u.id, name: u.name, role: u.role ?? 'MEMBER', colourIndex: u.colourIndex ?? 9, joinedAt: u.joinedAt, isCurrentUser: u.id === viewer.id })),
    version: hh.version,
  };
}

function newCode(): string {
  const chars = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
  return Array.from({ length: 6 }, () => chars[Math.floor(Math.random() * chars.length)]).join('');
}

function tokenResponse(u: UserRec, status = 200) {
  setSessionUserId(u.id);
  const accessTokenExpiresAt = new Date(Date.now() + 15 * 60_000).toISOString();
  return HttpResponse.json({ accessToken: tokenFor(u.id), accessTokenExpiresAt, user: toMe(u) }, { status });
}

export const accountHandlers = [
  http.post(`${BASE}/auth/signup`, guard(async ({ request }) => {
    const b = await body<{ name: string; email: string; password: string }>(request);
    const fieldErrors = [];
    if (!b.name?.trim()) fieldErrors.push({ field: 'name', code: 'REQUIRED', message: 'Required' });
    if (!b.email?.includes('@')) fieldErrors.push({ field: 'email', code: 'INVALID_FORMAT', message: 'Invalid' });
    if (!b.password || b.password.length < 8) fieldErrors.push({ field: 'password', code: 'TOO_SHORT', message: 'Too short' });
    if (fieldErrors.length) return problem(400, 'VALIDATION_FAILED', 'Invalid input', { fieldErrors });
    if (db.users.some((u) => u.email.toLowerCase() === b.email.toLowerCase())) return problem(409, 'EMAIL_TAKEN');
    const u: UserRec = { id: uid('user'), name: b.name.trim(), email: b.email.trim(), password: b.password, briefingTime: '07:30', householdId: null, role: null, colourIndex: null, joinedAt: nowIso(), failedLogins: 0 };
    db.users.push(u);
    save();
    return tokenResponse(u, 201);
  })),
  http.post(`${BASE}/auth/login`, guard(async ({ request }) => {
    const b = await body<{ email: string; password: string }>(request);
    const u = db.users.find((x) => x.email.toLowerCase() === (b.email ?? '').trim().toLowerCase());
    if (u && u.failedLogins >= 5) return problem(423, 'ACCOUNT_LOCKED', 'Locked', { retryAfterSeconds: 900 });
    if (!u || u.password !== b.password) {
      if (u) u.failedLogins += 1;
      save();
      return problem(401, 'INVALID_CREDENTIALS');
    }
    u.failedLogins = 0;
    save();
    return tokenResponse(u);
  })),
  http.post(`${BASE}/auth/refresh`, guard(({ request }) => {
    if (request.headers.get('X-HOMI-Refresh') !== '1') return problem(403, 'FORBIDDEN_ACTION');
    const id = getSessionUserId();
    const u = id ? db.users.find((x) => x.id === id) : undefined;
    if (!u) return problem(401, 'REFRESH_INVALID');
    return tokenResponse(u);
  })),
  http.post(`${BASE}/auth/logout`, guard(() => {
    setSessionUserId(null);
    return noContent();
  })),
  http.post(`${BASE}/auth/password`, guard(async ({ request }) => {
    const u = requireUser(request);
    const b = await body<{ currentPassword: string; newPassword: string }>(request);
    if (b.currentPassword !== u.password) return problem(400, 'VALIDATION_FAILED', 'Wrong password', { fieldErrors: [{ field: 'currentPassword', code: 'INVALID_VALUE', message: 'Wrong password' }] });
    u.password = b.newPassword;
    save();
    return noContent();
  })),

  http.post(`${BASE}/auth/password-reset/request`, guard(async ({ request }) => {
    const b = await body<{ email: string }>(request);
    if (!b.email?.includes('@')) return problem(400, 'VALIDATION_FAILED', 'Invalid input', { fieldErrors: [{ field: 'email', code: 'INVALID_FORMAT', message: 'Invalid' }] });
    const u = db.users.find((x) => x.email.toLowerCase() === b.email.trim().toLowerCase());
    if (u) {
      u.resetToken = uid('reset');
      save();
      // Mock mode sends no email, so the link for the made-up account goes to the browser console.
      if (import.meta.env.MODE !== 'test') console.warn(`[mock email] ${window.location.origin}/reset-password#token=${u.resetToken}`);
    }
    return HttpResponse.json({ message: "If an account exists, we've sent an email." }, { status: 202 });
  })),
  http.post(`${BASE}/auth/password-reset/confirm`, guard(async ({ request }) => {
    const b = await body<{ token: string; newPassword: string }>(request);
    if (!b.newPassword || b.newPassword.length < 8) return problem(400, 'VALIDATION_FAILED', 'Invalid input', { fieldErrors: [{ field: 'newPassword', code: 'TOO_SHORT', message: 'Too short' }] });
    const u = db.users.find((x) => x.resetToken && x.resetToken === b.token);
    if (!u) return problem(401, 'RESET_TOKEN_INVALID');
    delete u.resetToken;
    u.password = b.newPassword;
    u.failedLogins = 0;
    if (getSessionUserId() === u.id) setSessionUserId(null);
    save();
    return noContent();
  })),

  http.get(`${BASE}/me`, guard(({ request }) => HttpResponse.json(toMe(requireUser(request))))),
  http.patch(`${BASE}/me`, guard(async ({ request }) => {
    const u = requireUser(request);
    const b = await body<{ name?: string; briefingTime?: string }>(request);
    if (b.name !== undefined) u.name = b.name.trim();
    if (b.briefingTime !== undefined) u.briefingTime = b.briefingTime;
    save();
    return HttpResponse.json(toMe(u));
  })),
  http.delete(`${BASE}/me`, guard(async ({ request }) => {
    const u = requireUser(request);
    const b = await body<{ password: string }>(request);
    if (b.password !== u.password) return problem(400, 'VALIDATION_FAILED', 'Wrong password', { fieldErrors: [{ field: 'password', code: 'INVALID_VALUE', message: 'Wrong password' }] });
    const others = db.users.filter((x) => x.householdId === u.householdId && x.id !== u.id);
    if (u.role === 'OWNER' && others.length) return problem(409, 'OWNER_MUST_TRANSFER');
    if (u.role === 'OWNER') db.households = db.households.filter((h) => h.id !== u.householdId);
    db.users = db.users.filter((x) => x.id !== u.id);
    setSessionUserId(null);
    save();
    return noContent();
  })),
  http.get(`${BASE}/me/notification-settings`, guard(({ request }) => {
    const u = requireUser(request);
    const s = db.notificationSettings[u.id] ?? {};
    return HttpResponse.json({ pushPermissionRegistered: Boolean(db.pushTokens[u.id]), types: ALL_TYPES.map((type) => ({ type, enabled: s[type] ?? true })) });
  })),
  http.put(`${BASE}/me/notification-settings`, guard(async ({ request }) => {
    const u = requireUser(request);
    const b = await body<{ types: { type: string; enabled: boolean }[] }>(request);
    db.notificationSettings[u.id] = Object.fromEntries(b.types.map((t) => [t.type, t.enabled]));
    save();
    return HttpResponse.json({ pushPermissionRegistered: Boolean(db.pushTokens[u.id]), types: b.types });
  })),

  http.post(`${BASE}/households`, guard(async ({ request }) => {
    const u = requireUser(request);
    if (u.householdId) return problem(409, 'ALREADY_IN_HOUSEHOLD');
    const b = await body<{ name: string; timezone?: string }>(request);
    if (!b.name?.trim()) return problem(400, 'VALIDATION_FAILED', 'Invalid', { fieldErrors: [{ field: 'name', code: 'REQUIRED', message: 'Required' }] });
    const rules: Record<string, boolean> = {};
    RULE_IDS.forEach((r) => (rules[r] = r !== 'R10'));
    const hh: HouseholdRec = { id: uid('hh'), name: b.name.trim(), timezone: b.timezone ?? 'Asia/Kolkata', diet: null, cuisines: [], inviteCode: newCode(), version: 1, staples: [...STAPLE_IDS], rules };
    db.households.push(hh);
    u.householdId = hh.id;
    u.role = 'OWNER';
    u.colourIndex = 1;
    u.joinedAt = nowIso();
    save();
    return HttpResponse.json(toHousehold(hh, u), { status: 201 });
  })),
  http.post(`${BASE}/households/join`, guard(async ({ request }) => {
    const u = requireUser(request);
    if (u.householdId) return problem(409, 'ALREADY_IN_HOUSEHOLD');
    const b = await body<{ inviteCode: string }>(request);
    const hh = db.households.find((h) => h.inviteCode === (b.inviteCode ?? '').toUpperCase());
    if (!hh) return problem(404, 'INVITE_CODE_INVALID');
    const members = db.users.filter((x) => x.householdId === hh.id);
    if (members.length >= 10) return problem(409, 'HOUSEHOLD_FULL');
    const used = new Set(members.map((m) => m.colourIndex));
    u.householdId = hh.id;
    u.role = 'MEMBER';
    u.colourIndex = Array.from({ length: 10 }, (_, i) => i + 1).find((i) => !used.has(i)) ?? 9;
    u.joinedAt = nowIso();
    members.forEach((m) => notify(m.id, 'HOUSEHOLD', `${u.name} joined your household`, 'Say hello and share a chore.', '/household'));
    save();
    return HttpResponse.json(toHousehold(hh, u));
  })),
  http.get(`${BASE}/household`, guard(({ request }) => {
    const { user, hh } = requireMember(request);
    return HttpResponse.json(toHousehold(hh, user));
  })),
  http.patch(`${BASE}/household`, guard(async ({ request }) => {
    const { user, hh } = requireOwner(request);
    const b = await body<Partial<{ name: string; timezone: string; dietaryPreference: HouseholdRec['diet']; preferredCuisines: HouseholdRec['cuisines']; version: number }>>(request);
    if (b.version !== undefined && b.version !== hh.version) return problem(409, 'STALE_VERSION', 'Stale', { current: toHousehold(hh, user) });
    if (b.name !== undefined) hh.name = b.name.trim();
    if (b.timezone !== undefined) hh.timezone = b.timezone;
    if (b.dietaryPreference !== undefined) hh.diet = b.dietaryPreference;
    if (b.preferredCuisines !== undefined) hh.cuisines = b.preferredCuisines;
    hh.version += 1;
    save();
    return HttpResponse.json(toHousehold(hh, user));
  })),
  http.post(`${BASE}/household/invite-code/regenerate`, guard(({ request }) => {
    const { hh } = requireOwner(request);
    hh.inviteCode = newCode();
    save();
    return HttpResponse.json({ inviteCode: hh.inviteCode });
  })),
  http.delete(`${BASE}/household/members/:userId`, guard(({ request, params }) => {
    const { user, hh } = requireOwner(request);
    if (params.userId === user.id) return problem(409, 'INVALID_STATE');
    const target = db.users.find((u) => u.id === params.userId && u.householdId === hh.id);
    if (!target) return problem(404, 'NOT_FOUND');
    target.householdId = null;
    target.role = null;
    save();
    return noContent();
  })),
  http.post(`${BASE}/household/transfer-ownership`, guard(async ({ request }) => {
    const { user, hh } = requireOwner(request);
    const b = await body<{ userId: string }>(request);
    const target = db.users.find((u) => u.id === b.userId && u.householdId === hh.id);
    if (!target) return problem(404, 'NOT_FOUND');
    target.role = 'OWNER';
    user.role = 'MEMBER';
    hh.version += 1;
    save();
    return HttpResponse.json(toHousehold(hh, user));
  })),
  http.post(`${BASE}/household/leave`, guard(({ request }) => {
    const { user } = requireMember(request);
    if (user.role === 'OWNER') return problem(409, 'OWNER_CANNOT_LEAVE');
    user.householdId = null;
    user.role = null;
    save();
    return noContent();
  })),
  http.delete(`${BASE}/household`, guard(async ({ request }) => {
    const { hh } = requireOwner(request);
    const b = await body<{ confirmName: string }>(request);
    if (b.confirmName !== hh.name) return problem(409, 'CONFIRMATION_MISMATCH');
    db.users.filter((u) => u.householdId === hh.id).forEach((u) => {
      u.householdId = null;
      u.role = null;
    });
    db.households = db.households.filter((h) => h.id !== hh.id);
    save();
    return noContent();
  })),
  http.get(`${BASE}/household/pantry-staples`, guard(({ request }) => {
    const { hh } = requireMember(request);
    return HttpResponse.json(hh.staples.map(ingredientRef));
  })),
  http.put(`${BASE}/household/pantry-staples`, guard(async ({ request }) => {
    const { hh } = requireOwner(request);
    const b = await body<{ ingredientIds: string[] }>(request);
    hh.staples = Array.from(new Set(b.ingredientIds));
    save();
    return HttpResponse.json(hh.staples.map(ingredientRef));
  })),
  http.get(`${BASE}/household/rules`, guard(({ request }) => {
    const { hh } = requireOwner(request);
    return HttpResponse.json(RULES.map((r) => ({ ...r, enabled: hh.rules[r.ruleId] ?? true })));
  })),
  http.put(`${BASE}/household/rules`, guard(async ({ request }) => {
    const { hh } = requireOwner(request);
    const b = await body<{ rules: { ruleId: string; enabled: boolean }[] }>(request);
    b.rules.forEach((r) => (hh.rules[r.ruleId] = r.enabled));
    save();
    return HttpResponse.json(RULES.map((r) => ({ ...r, enabled: hh.rules[r.ruleId] ?? true })));
  })),
];
