import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import type { Me, TokenResponse } from '@/api/contract';
import { api, refreshAccessToken, setSessionExpiredHandler } from '@/lib/apiClient';
import { tokenStore } from '@/lib/auth/tokenStore';
import { disablePush } from '@/lib/push/push';
import { QUERY_ROOTS } from '@/lib/queryRoots';
import { clearSessionState } from '@/lib/hooks/useSessionState';

type Status = 'starting' | 'anonymous' | 'authenticated';

interface AuthContextValue {
  status: Status;
  me: Me | null;
  meLoading: boolean;
  /** Set when a 401 could not be refreshed; the login page shows the PRD message. */
  sessionExpired: boolean;
  login: (email: string, password: string) => Promise<void>;
  signup: (name: string, email: string, password: string) => Promise<void>;
  logout: () => Promise<void>;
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

  const acceptToken = useCallback(
    async (res: TokenResponse) => {
      tokenStore.set(res.accessToken);
      setSessionExpired(false);
      await queryClient.fetchQuery({ queryKey: meKey, queryFn: () => api.get<Me>('/me') });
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

  const logout = useCallback(async () => {
    try {
      await disablePush();
    } catch {
      // Push cleanup must not block logging out.
    }
    try {
      await api.post('/auth/logout', undefined, { headers: { 'X-HOMI-Refresh': '1' } });
    } finally {
      tokenStore.set(null);
      queryClient.clear();
      clearSessionState();
    }
  }, [queryClient]);

  const status: Status = !started ? 'starting' : token ? 'authenticated' : 'anonymous';

  const value = useMemo<AuthContextValue>(
    () => ({
      status,
      me: meQuery.data ?? null,
      meLoading: Boolean(token) && meQuery.isPending,
      sessionExpired,
      login,
      signup,
      logout,
      refetchMe: meQuery.refetch,
    }),
    [status, meQuery.data, meQuery.isPending, meQuery.refetch, token, sessionExpired, login, signup, logout],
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
