import { useQuery } from '@tanstack/react-query';
import type { Briefing, WhatsNextItem } from '@/api/contract';
import { api } from '@/lib/apiClient';
import { QUERY_ROOTS } from '@/lib/queryRoots';

export function useWhatsNext() {
  return useQuery({ queryKey: [QUERY_ROOTS.whatsNext], queryFn: () => api.get<WhatsNextItem[]>('/whats-next'), refetchInterval: 5 * 60_000 });
}

/** `204` before the user's briefing time → `null`, and the card is hidden (DESIGN §7.17). */
export function useBriefing() {
  return useQuery({ queryKey: [QUERY_ROOTS.briefing, 'today'], queryFn: async () => (await api.get<Briefing | undefined>('/briefing/today')) ?? null });
}
