import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import type { AppNotification, Page } from '@/api/contract';
import { api } from '@/lib/apiClient';
import { QUERY_ROOTS } from '@/lib/queryRoots';

export const notificationKeys = {
  all: [QUERY_ROOTS.notifications] as const,
  list: () => [QUERY_ROOTS.notifications, 'list'] as const,
  unread: () => [QUERY_ROOTS.notifications, 'unread-count'] as const,
};

export function useNotifications() {
  return useQuery({
    queryKey: notificationKeys.list(),
    queryFn: () => api.get<Page<AppNotification>>('/notifications', { size: 100 }),
  });
}

/** Header bell badge. Polls gently; the list refreshes on focus (PRD A10). */
export function useUnreadCount() {
  return useQuery({
    queryKey: notificationKeys.unread(),
    queryFn: () => api.get<{ count: number }>('/notifications/unread-count'),
    refetchInterval: 60_000,
    select: (d) => d.count,
  });
}

export function useMarkRead() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (id: string) => api.post<void>(`/notifications/${id}/read`),
    onMutate: async (id) => {
      await qc.cancelQueries({ queryKey: notificationKeys.list() });
      const prev = qc.getQueryData<Page<AppNotification>>(notificationKeys.list());
      if (prev) qc.setQueryData(notificationKeys.list(), { ...prev, items: prev.items.map((n) => (n.id === id ? { ...n, read: true } : n)) });
      return { prev };
    },
    onError: (_e, _id, ctx) => ctx?.prev && qc.setQueryData(notificationKeys.list(), ctx.prev),
    onSettled: () => qc.invalidateQueries({ queryKey: notificationKeys.all }),
  });
}

export function useMarkAllRead() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: () => api.post<void>('/notifications/read-all'),
    onSettled: () => qc.invalidateQueries({ queryKey: notificationKeys.all }),
  });
}
