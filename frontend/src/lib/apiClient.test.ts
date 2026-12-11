import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { refreshAccessToken } from './apiClient';
import { tokenStore } from './auth/tokenStore';

const ok = () =>
  new Response(JSON.stringify({ accessToken: 'fresh-token', accessTokenExpiresAt: '2026-12-11T10:15:00Z', user: {} }), { status: 200 });
const problem = (status: number, extra: Record<string, unknown> = {}) =>
  new Response(JSON.stringify({ status, code: status === 429 ? 'RATE_LIMITED' : 'REFRESH_INVALID', ...extra }), {
    status,
    headers: { 'Content-Type': 'application/problem+json' },
  });

describe('refreshAccessToken', () => {
  beforeEach(() => {
    vi.useFakeTimers();
    tokenStore.set('old-token');
  });
  afterEach(async () => {
    // The in-flight refresh is forgotten on the next tick; let that happen before the next test.
    await vi.runAllTimersAsync();
    vi.useRealTimers();
    vi.unstubAllGlobals();
  });

  it('waits out a rate limit and keeps the user signed in', async () => {
    const fetchMock = vi.fn().mockResolvedValueOnce(problem(429, { retryAfterSeconds: 2 })).mockResolvedValueOnce(ok());
    vi.stubGlobal('fetch', fetchMock);
    const result = refreshAccessToken();
    await vi.advanceTimersByTimeAsync(2000);
    await expect(result).resolves.toBe(true);
    expect(fetchMock).toHaveBeenCalledTimes(2);
    expect(tokenStore.get()).toBe('fresh-token');
  });

  it('signs out at once when the refresh cookie is refused', async () => {
    const fetchMock = vi.fn().mockResolvedValue(problem(401));
    vi.stubGlobal('fetch', fetchMock);
    await expect(refreshAccessToken()).resolves.toBe(false);
    expect(fetchMock).toHaveBeenCalledTimes(1);
    expect(tokenStore.get()).toBeNull();
  });

  it('gives up after three busy answers', async () => {
    const fetchMock = vi.fn().mockImplementation(() => Promise.resolve(problem(503)));
    vi.stubGlobal('fetch', fetchMock);
    const result = refreshAccessToken();
    await vi.advanceTimersByTimeAsync(60_000);
    await expect(result).resolves.toBe(false);
    expect(fetchMock).toHaveBeenCalledTimes(4);
  });
});
