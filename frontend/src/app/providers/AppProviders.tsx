import type { ReactNode } from 'react';
import { MutationCache, QueryCache, QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { ToastProvider, TooltipProvider } from '@/design-system';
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

export const queryClient: QueryClient = new QueryClient({
  queryCache: new QueryCache({ onError: (error) => onHouseholdRequired(error, queryClient) }),
  mutationCache: new MutationCache({ onError: (error) => onHouseholdRequired(error, queryClient) }),
  defaultOptions: {
    queries: {
      // The API client already retries network errors on GET (API.md §14.3).
      retry: false,
      refetchOnWindowFocus: true, // PRD A10: refresh on focus and navigation
      staleTime: 15_000,
    },
    mutations: { retry: false },
  },
});

export function AppProviders({ children }: { children: ReactNode }) {
  return (
    <QueryClientProvider client={queryClient}>
      <TooltipProvider delayDuration={400}>
        <ToastProvider>
          <AuthProvider>{children}</AuthProvider>
        </ToastProvider>
      </TooltipProvider>
    </QueryClientProvider>
  );
}
