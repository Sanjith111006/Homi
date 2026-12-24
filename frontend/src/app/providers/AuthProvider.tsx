import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import type { Me, TokenResponse } from '@/api/contract';
import { api, refreshAccessToken, setSessionExpiredHandler } from '@/lib/apiClient';
import { tokenStore } from '@/lib/auth/tokenStore';
import { clearRecentUndo } from '@/lib/actions/recentUndo';
import { disablePush, onForegroundPush } from '@/lib/push/push';
import { QUERY_ROOTS } from '@/lib/queryRoots';
import { clearSessionState } from '@/lib/hooks/useSessionState';

type Status = 'starting' | 'anonymous' | 'authenticated';

interface AuthContextValue {
  status: Status;
  me: Me | null;
  meLoading: boolean;
  /** Set when a 401 could not be refreshed; the login page shows the PRD message. */
  sessionExpired: boolean;
  /** True after a deliberate logout, so the guard sends people to a plain login page (no `?next=`). */
  signedOut: boolean;
  login: (email: string, password: string) => Promise<void>;
  signup: (name: string, email: string, password: string) => Promise<void>;
  logout: () => Promise<void>;
  /** Forgets the signed-in user in this browser, once the server has already ended the session. */
  endSession: () => void;
  refetchMe: () => Promise<unknown>;
}

const AuthContext = createContext<AuthContextValue | null>(null);
export const meKey = [QUERY_ROOTS.me] as const;

/**
 * Session lifecycle (ARCHITECTURE §9.2): on start the SPA calls refresh; the access token
 * lives only in memory. `/me` drives every route guard.
 */
export function AuthProvider({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient();
  const [token, setToken] = useState<string | null>(tokenStore.get());
  const [started, setStarted] = useState(false);
  const [sessionExpired, setSessionExpired] = useState(false);
  const [signedOut, setSignedOut] = useState(false);

  useEffect(() => tokenStore.subscribe(setToken), []);

  useEffect(() => {
    let cancelled = false;
    refreshAccessToken().finally(() => {
      if (!cancelled) setStarted(true);
    });
    return () => {
      cancelled = true;
    };
  }, []);

  useEffect(() => {
    setSessionExpiredHandler(() => {
      tokenStore.set(null);
      queryClient.clear();
      setSessionExpired(true);
    });
  }, [queryClient]);

  const meQuery = useQuery({
    queryKey: meKey,
    queryFn: () => api.get<Me>('/me'),
    enabled: Boolean(token),
    staleTime: 60_000,
  });

  // While the app is on screen the service worker stays quiet, so refresh the list and the bell badge instead.
  useEffect(() => {
    if (!token) return;
    return onForegroundPush(() => void queryClient.invalidateQueries({ queryKey: [QUERY_ROOTS.notifications] }));
  }, [token, queryClient]);

  const acceptToken = useCallback(
    async (res: TokenResponse) => {
      // The token response already carries the user (API.md §3.2), so no extra /me round trip.
      queryClient.setQueryData(meKey, res.user);
      tokenStore.set(res.accessToken);
      setSessionExpired(false);
      setSignedOut(false);
    },
    [queryClient],
  );

  const login = useCallback(
    async (email: string, password: string) => {
      const res = await api.post<TokenResponse>('/auth/login', { email, password });
      await acceptToken(res);
    },
    [acceptToken],
  );

  const signup = useCallback(
    async (name: string, email: string, password: string) => {
      const res = await api.post<TokenResponse>('/auth/signup', { name, email, password });
      await acceptToken(res);
    },
    [acceptToken],
  );

  const endSession = useCallback(() => {
    setSignedOut(true);
    setSessionExpired(false);
    tokenStore.set(null);
    queryClient.clear();
    clearSessionState();
    clearRecentUndo();
  }, [queryClient]);

  const logout = useCallback(async () => {
    try {
      await disablePush();
    } catch {
      // Push cleanup must not block logging out.
    }
    try {
      await api.post('/auth/logout', undefined, { headers: { 'X-HOMI-Refresh': '1' } });
    } finally {
      endSession();
    }
  }, [endSession]);

  const status: Status = !started ? 'starting' : token ? 'authenticated' : 'anonymous';

  const value = useMemo<AuthContextValue>(
    () => ({
      status,
      me: meQuery.data ?? null,
      meLoading: Boolean(token) && meQuery.isPending,
      sessionExpired,
      signedOut,
      login,
      signup,
      logout,
      endSession,
      refetchMe: meQuery.refetch,
    }),
    [status, meQuery.data, meQuery.isPending, meQuery.refetch, token, sessionExpired, signedOut, login, signup, logout, endSession],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}

/** The signed-in member. Only call below the household guard. */
export function useMe(): Me {
  const { me } = useAuth();
  if (!me) throw new Error('useMe called without a signed-in user');
  return me;
}
