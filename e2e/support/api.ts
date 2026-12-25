import { randomUUID } from 'node:crypto';
import { expect, type APIRequestContext } from '@playwright/test';

/**
 * Test-data builders (ARCHITECTURE.md §16.1: tests create their own data and never use the demo seed).
 *
 * Each builder talks to the real API through a Playwright request context. Pass `page.request` or
 * `context.request`: it shares the browser's cookie jar, so the refresh cookie set by sign-up also
 * signs the browser in on its next page load.
 */

export const TEST_TIMEZONE = 'Asia/Kolkata';
/** Fictional, local-only test password. Never a real one. */
export const TEST_PASSWORD = 'e2e-pass-123';

export interface TestUser {
  id: string;
  name: string;
  email: string;
  password: string;
  accessToken: string;
}

export interface TestHousehold {
  id: string;
  name: string;
  inviteCode: string;
}

export function uniqueEmail(prefix: string): string {
  return `${prefix}.${randomUUID().slice(0, 8)}@example.com`;
}

/** Today's date in the test time zone, as the API writes it (YYYY-MM-DD). */
export function isoDate(offsetDays = 0): string {
  const d = new Date(Date.now() + offsetDays * 86_400_000);
  return new Intl.DateTimeFormat('en-CA', { timeZone: TEST_TIMEZONE, year: 'numeric', month: '2-digit', day: '2-digit' }).format(d);
}

/** MON..SUN for a date in the test time zone. */
export function weekdayCode(offsetDays = 0): string {
  const d = new Date(Date.now() + offsetDays * 86_400_000);
  return new Intl.DateTimeFormat('en-US', { timeZone: TEST_TIMEZONE, weekday: 'short' }).format(d).toUpperCase().slice(0, 3);
}

export class Api {
  constructor(
    private readonly request: APIRequestContext,
    private token?: string,
  ) {}

  private headers(write: boolean): Record<string, string> {
    return {
      ...(this.token ? { Authorization: `Bearer ${this.token}` } : {}),
      // API.md §5.2: every write carries a fresh UUID.
      ...(write ? { 'Idempotency-Key': randomUUID() } : {}),
    };
  }

  private async send<T>(method: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE', path: string, data?: unknown): Promise<T> {
    let res = await this.request.fetch(`/api/v1${path}`, { method, data, headers: this.headers(method !== 'GET') });
    // Sign-up and login are rate limited per client (API.md §12). Parallel tests can hit it, so wait as told.
    for (let attempt = 0; res.status() === 429 && attempt < 4; attempt++) {
      const body = (await res.json().catch(() => ({}))) as { retryAfterSeconds?: number };
      await new Promise((r) => setTimeout(r, ((body.retryAfterSeconds ?? 5) + 1) * 1000));
      res = await this.request.fetch(`/api/v1${path}`, { method, data, headers: this.headers(method !== 'GET') });
    }
    expect(res.ok(), `${method} ${path} → ${res.status()} ${await res.text()}`).toBe(true);
    return res.status() === 204 ? (undefined as T) : ((await res.json()) as T);
  }

  async signUp(name: string, email = uniqueEmail(name.split(' ')[0]!.toLowerCase())): Promise<TestUser> {
    const res = await this.send<{ accessToken: string; user: { id: string } }>('POST', '/auth/signup', { name, email, password: TEST_PASSWORD });
    this.token = res.accessToken;
    return { id: res.user.id, name, email, password: TEST_PASSWORD, accessToken: res.accessToken };
  }

  async createHousehold(name: string): Promise<TestHousehold> {
    const h = await this.send<{ id: string; name: string; inviteCode: string }>('POST', '/households', { name, timezone: TEST_TIMEZONE });
    return { id: h.id, name: h.name, inviteCode: h.inviteCode };
  }

  async joinHousehold(inviteCode: string): Promise<void> {
    await this.send('POST', '/households/join', { inviteCode });
  }

  get<T>(path: string): Promise<T> {
    return this.send<T>('GET', path);
  }

  post<T>(path: string, data?: unknown): Promise<T> {
    return this.send<T>('POST', path, data);
  }

  put<T>(path: string, data?: unknown): Promise<T> {
    return this.send<T>('PUT', path, data);
  }

  patch<T>(path: string, data?: unknown): Promise<T> {
    return this.send<T>('PATCH', path, data);
  }

  /** A catalogue ingredient by name (DATABASE.md seed), for pantry, shopping and recipe data. */
  async ingredient(name: string): Promise<{ id: string; name: string; canonicalUnit: string }> {
    const found = await this.get<{ id: string; name: string; canonicalUnit: string }[]>(`/ingredients?q=${encodeURIComponent(name)}`);
    const match = found.find((i) => i.name.toLowerCase() === name.toLowerCase()) ?? found[0];
    expect(match, `ingredient "${name}" in the catalogue`).toBeTruthy();
    return match!;
  }

  /** Adds stock to the pantry; expiry in days from today, or none. */
  async addPantryStock(name: string, amount: number, expiresInDays?: number): Promise<{ id: string }> {
    const ing = await this.ingredient(name);
    return this.post('/pantry-items', {
      ingredientId: ing.id,
      quantity: { amount, unit: ing.canonicalUnit },
      ...(expiresInDays === undefined ? {} : { expiryDate: isoDate(expiresInDays) }),
    });
  }

  async addClothing(item: { name: string; category: string; colour: string; occasions: string[]; seasons?: string[] }): Promise<{ id: string }> {
    return this.post('/wardrobe/items', { seasons: ['ALL'], ...item });
  }

  async createTask(task: { title: string; dueDate?: string | null; dueTime?: string | null; priority?: 'LOW' | 'MEDIUM' | 'HIGH' }): Promise<{ id: string }> {
    return this.send('POST', '/tasks', { priority: 'MEDIUM', ...task });
  }
}

/** A signed-up owner with a household: the starting point of most journeys. */
export async function ownerWithHousehold(request: APIRequestContext, name = 'Asha Rao', household = 'Rao home') {
  const api = new Api(request);
  const user = await api.signUp(name);
  const home = await api.createHousehold(household);
  return { api, user, home };
}
