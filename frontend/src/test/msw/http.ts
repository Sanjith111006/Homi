import { HttpResponse } from 'msw';
import type { Page } from '@/api/contract';
import { db, getSessionUserId, save, userIdFromToken, type UserRec, type HouseholdRec, type MockDb } from './db';

export const BASE = '/api/v1';

export function problem(status: number, code: string, detail = code, extra: Record<string, unknown> = {}) {
  return HttpResponse.json(
    { type: `https://homi.app/errors/${code.toLowerCase().replace(/_/g, '-')}`, title: code, status, detail, instance: '', code, requestId: 'mock', ...extra },
    { status, headers: { 'Content-Type': 'application/problem+json' } },
  );
}

export class HttpError extends Error {
  constructor(readonly response: Response) {
    super('http');
  }
}

/** USER level: authenticated (API.md §2.7). */
export function requireUser(request: Request): UserRec {
  const header = request.headers.get('Authorization');
  const userId = userIdFromToken(header?.replace(/^Bearer /, '') ?? null);
  const user = userId ? db.users.find((u) => u.id === userId) : undefined;
  if (!user || getSessionUserId() !== user.id) throw new HttpError(problem(401, 'UNAUTHENTICATED'));
  return user;
}

/** MEMBER level: authenticated and in a household. */
export function requireMember(request: Request): { user: UserRec; hh: HouseholdRec } {
  const user = requireUser(request);
  const hh = db.households.find((h) => h.id === user.householdId);
  if (!hh) throw new HttpError(problem(403, 'HOUSEHOLD_REQUIRED'));
  return { user, hh };
}

export function requireOwner(request: Request) {
  const ctx = requireMember(request);
  if (ctx.user.role !== 'OWNER') throw new HttpError(problem(403, 'OWNER_ONLY'));
  return ctx;
}

/** Wraps a resolver so thrown HttpErrors become responses, with a small realistic delay. */
export interface ResolverArgs {
  request: Request;
  params: Record<string, string | readonly string[] | undefined>;
}

export function guard(fn: (args: ResolverArgs) => Response | Promise<Response>) {
  return async (args: ResolverArgs) => {
    await new Promise((r) => setTimeout(r, import.meta.env.MODE === 'test' ? 0 : 120 + Math.random() * 180));
    try {
      return await fn(args);
    } catch (e) {
      if (e instanceof HttpError) return e.response;
      throw e;
    }
  };
}

export function paginate<T>(items: T[], url: URL): Page<T> {
  const page = Number(url.searchParams.get('page') ?? 0);
  const size = Math.min(100, Number(url.searchParams.get('size') ?? 50));
  return { items: items.slice(page * size, page * size + size), page, size, totalItems: items.length, totalPages: Math.max(1, Math.ceil(items.length / size)) };
}

export async function body<T>(request: Request): Promise<T> {
  try {
    return (await request.json()) as T;
  } catch {
    return {} as T;
  }
}

/**
 * The photo part of an upload, checked like the real API. The mock keeps it as a data URL so it survives a reload (the
 * real API returns a Cloudinary URL).
 */
export async function uploadedPhoto(request: Request): Promise<string> {
  const file = (await request.formData()).get('file');
  if (!(file instanceof Blob)) throw new HttpError(problem(400, 'VALIDATION_FAILED'));
  if (file.size > 5 * 1024 * 1024) throw new HttpError(problem(413, 'FILE_TOO_LARGE'));
  if (!['image/jpeg', 'image/png', 'image/webp'].includes(file.type)) throw new HttpError(problem(415, 'UNSUPPORTED_FILE_TYPE'));
  return new Promise((resolve) => {
    const reader = new FileReader();
    reader.onload = () => resolve(String(reader.result));
    reader.readAsDataURL(file);
  });
}

/** Saves the mock data; with localStorage full, the photo is kept for this session only. */
export function saveWithPhoto(): void {
  try {
    save();
  } catch {
    // localStorage full.
  }
}

export function notFound() {
  return problem(404, 'NOT_FOUND', 'This item no longer exists.');
}

/** Snapshot some collections; returns a function that restores them (used for Undo). */
export function snapshot<K extends keyof MockDb>(keys: K[]): () => void {
  const saved = keys.map((k) => [k, JSON.stringify(db[k])] as const);
  return () => {
    saved.forEach(([k, json]) => {
      (db as unknown as Record<string, unknown>)[k] = JSON.parse(json);
    });
  };
}

export const noContent = () => new HttpResponse(null, { status: 204 });
