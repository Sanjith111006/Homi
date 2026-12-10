import type { ProblemDetails, TokenResponse } from '@/api/contract';
import { tokenStore } from './auth/tokenStore';
import { ApiError } from './errors/ApiError';
import { newId } from './ids';

/**
 * The only way features talk to the server (ARCHITECTURE §5.3, AGENTS §7.2).
 * - prefixes /api/v1, attaches the in-memory access token and an X-Request-Id
 * - on 401 refreshes once, retries once, then signals "session expired"
 * - converts Problem Details into ApiError
 * - retries GETs on network errors (1 s, 3 s) and IK requests with the same key (API.md §14.3)
 */
export const API_BASE = '/api/v1';
const GET_RETRY_DELAYS_MS = [1000, 3000];

type Method = 'GET' | 'POST' | 'PATCH' | 'PUT' | 'DELETE';
type QueryValue = string | number | boolean | null | undefined | Array<string | number | boolean>;

export interface RequestOptions {
  query?: Record<string, QueryValue>;
  body?: unknown;
  /** Pass for endpoints marked IK. Reuse the same key for retries of one user action. */
  idempotencyKey?: string;
  /** Return the raw response text instead of JSON (e.g. /shopping/export). */
  text?: boolean;
  signal?: AbortSignal;
  /** Extra headers, e.g. X-HOMI-Refresh for /auth/logout (API.md §2.4). */
  headers?: Record<string, string>;
}

type SessionExpiredHandler = () => void;
let onSessionExpired: SessionExpiredHandler = () => undefined;
export function setSessionExpiredHandler(handler: SessionExpiredHandler): void {
  onSessionExpired = handler;
}

let refreshInFlight: Promise<boolean> | null = null;

/** Calls POST /auth/refresh once even if several requests hit 401 together. */
export function refreshAccessToken(): Promise<boolean> {
  if (!refreshInFlight) {
    refreshInFlight = (async () => {
      try {
        const res = await fetch(`${API_BASE}/auth/refresh`, {
          method: 'POST',
          credentials: 'same-origin',
          headers: { 'X-HOMI-Refresh': '1', 'X-Request-Id': newId() },
        });
        if (!res.ok) {
          tokenStore.set(null);
          return false;
        }
        const data = (await res.json()) as TokenResponse;
        tokenStore.set(data.accessToken);
        return true;
      } catch {
        return false;
      } finally {
        setTimeout(() => {
          refreshInFlight = null;
        }, 0);
      }
    })();
  }
  return refreshInFlight;
}

function buildUrl(path: string, query?: RequestOptions['query']): string {
  const params = new URLSearchParams();
  if (query) {
    for (const [key, value] of Object.entries(query)) {
      if (value === undefined || value === null || value === '') continue;
      if (Array.isArray(value)) value.forEach((v) => params.append(key, String(v)));
      else params.append(key, String(value));
    }
  }
  const qs = params.toString();
  return `${API_BASE}${path}${qs ? `?${qs}` : ''}`;
}

async function toApiError(res: Response): Promise<ApiError> {
  let problem: Partial<ProblemDetails> = {};
  try {
    problem = (await res.json()) as Partial<ProblemDetails>;
  } catch {
    // Non-JSON error body: fall back to the status code only.
  }
  return ApiError.fromProblem(problem, res.status);
}

const wait = (ms: number) => new Promise((resolve) => setTimeout(resolve, ms));

async function send(method: Method, path: string, options: RequestOptions, attempt: number, refreshed: boolean): Promise<Response> {
  const headers: Record<string, string> = { 'X-Request-Id': newId(), Accept: 'application/json', ...options.headers };
  const token = tokenStore.get();
  if (token) headers.Authorization = `Bearer ${token}`;
  if (options.idempotencyKey) headers['Idempotency-Key'] = options.idempotencyKey;

  let body: BodyInit | undefined;
  if (options.body instanceof FormData) {
    body = options.body;
  } else if (options.body !== undefined) {
    headers['Content-Type'] = 'application/json';
    body = JSON.stringify(options.body);
  }

  let res: Response;
  try {
    res = await fetch(buildUrl(path, options.query), { method, headers, body, credentials: 'same-origin', signal: options.signal });
  } catch (err) {
    if (options.signal?.aborted) throw err;
    const canRetry = method === 'GET' || Boolean(options.idempotencyKey);
    if (canRetry && attempt < GET_RETRY_DELAYS_MS.length) {
      await wait(GET_RETRY_DELAYS_MS[attempt]);
      return send(method, path, options, attempt + 1, refreshed);
    }
    throw ApiError.network();
  }

  if (res.status === 401 && !refreshed && !path.startsWith('/auth/')) {
    const ok = await refreshAccessToken();
    if (ok) return send(method, path, options, attempt, true);
    onSessionExpired();
  }
  return res;
}

export async function request<T>(method: Method, path: string, options: RequestOptions = {}): Promise<T> {
  const res = await send(method, path, options, 0, false);
  if (!res.ok) throw await toApiError(res);
  if (res.status === 204) return undefined as T;
  if (options.text) return (await res.text()) as T;
  const contentType = res.headers.get('Content-Type') ?? '';
  if (!contentType.includes('json')) return undefined as T;
  return (await res.json()) as T;
}

export const api = {
  get: <T>(path: string, query?: RequestOptions['query'], opts?: Omit<RequestOptions, 'query'>) =>
    request<T>('GET', path, { ...opts, query }),
  post: <T>(path: string, body?: unknown, opts?: Omit<RequestOptions, 'body'>) => request<T>('POST', path, { ...opts, body }),
  patch: <T>(path: string, body?: unknown, opts?: Omit<RequestOptions, 'body'>) => request<T>('PATCH', path, { ...opts, body }),
  put: <T>(path: string, body?: unknown, opts?: Omit<RequestOptions, 'body'>) => request<T>('PUT', path, { ...opts, body }),
  delete: <T>(path: string, query?: RequestOptions['query']) => request<T>('DELETE', path, { query }),
};
