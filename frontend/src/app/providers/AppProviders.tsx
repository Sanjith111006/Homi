import type { ReactNode } from 'react';
import { MutationCache, QueryCache, QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { ToastProvider, TooltipProvider, WriteGuard } from '@/design-system';
import { useOnline } from '@/lib/hooks/useOnline';
import { isApiError } from '@/lib/errors/ApiError';
import { tokenStore } from '@/lib/auth/tokenStore';
import { AuthProvider } from './AuthProvider';

function onHouseholdRequired(error: unknown, client: QueryClient) {
  // 403 HOUSEHOLD_REQUIRED: clear cached data and let the guard route to onboarding (API.md §14.3).
  if (isApiError(error) && error.code === 'HOUSEHOLD_REQUIRED' && tokenStore.get()) {
    client.removeQueries({ predicate: (q) => q.queryKey[0] !== 'me' });
    void client.invalidateQueries({ queryKey: ['me'] });
  }
}

/** 409 STALE_VERSION: load the latest data, so the open form shows it and the next save can work (API.md §14.3). */
function onStaleVersion(error: unknown, client: QueryClient) {
  if (isApiError(error) && error.code === 'STALE_VERSION') void client.invalidateQueries();
}

export const queryClient: QueryClient = new QueryClient({
  queryCache: new QueryCache({ onError: (error) => onHouseholdRequired(error, queryClient) }),
  mutationCache: new MutationCache({
    onError: (error) => {
      onHouseholdRequired(error, queryClient);
      onStaleVersion(error, queryClient);
    },
  }),
  defaultOptions: {
    queries: {
      // The API client already retries network errors on GET (API.md §14.3).
      retry: false,
      // Offline requests fail at once with "Try again" instead of waiting forever; they run again on reconnect.
      networkMode: 'always',
      refetchOnReconnect: true,
      refetchOnWindowFocus: true, // PRD A10: refresh on focus and navigation
      staleTime: 15_000,
    },
    // The default would hold offline changes back and send them later, but the banner says they are not saved.
    mutations: { retry: false, networkMode: 'always' },
  },
});

/** Write actions are off while offline, with a tooltip saying why (DESIGN §10.3). */
function OfflineGuard({ children }: { children: ReactNode }) {
  const online = useOnline();
  return <WriteGuard reason={online ? null : "You're offline. Changes won't be saved."}>{children}</WriteGuard>;
}

export function AppProviders({ children }: { children: ReactNode }) {
  return (
    <QueryClientProvider client={queryClient}>
      <TooltipProvider delayDuration={400}>
        <OfflineGuard>
          <ToastProvider>
            <AuthProvider>{children}</AuthProvider>
          </ToastProvider>
        </OfflineGuard>
      </TooltipProvider>
    </QueryClientProvider>
  );
}
