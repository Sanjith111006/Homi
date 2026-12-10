import { useMutation, useQueryClient } from '@tanstack/react-query';
import type { Household, Me } from '@/api/contract';
import { meKey } from '@/app/providers/AuthProvider';
import { api } from '@/lib/apiClient';

/**
 * After create or join, /me is fetched before routing so the household guard sees the new
 * household in the same render as the navigation (no bounce back to S4).
 */
function useAfterHousehold() {
  const qc = useQueryClient();
  return async () => {
    const me = await api.get<Me>('/me');
    return () => qc.setQueryData(meKey, me);
  };
}

export function useCreateHousehold() {
  const after = useAfterHousehold();
  return useMutation({
    mutationFn: async (name: string) => {
      const timezone = Intl.DateTimeFormat().resolvedOptions().timeZone;
      await api.post<Household>('/households', { name, timezone });
      return after();
    },
  });
}

export function useJoinHousehold() {
  const after = useAfterHousehold();
  return useMutation({
    mutationFn: async (inviteCode: string) => {
      await api.post<Household>('/households/join', { inviteCode });
      return after();
    },
  });
}
