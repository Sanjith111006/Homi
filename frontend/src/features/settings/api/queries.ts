import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import type { Me, NotificationSettings, NotificationType } from '@/api/contract';
import { meKey } from '@/app/providers/AuthProvider';
import { api, request } from '@/lib/apiClient';
import { QUERY_ROOTS } from '@/lib/queryRoots';

const notificationSettingsKey = [QUERY_ROOTS.me, 'notification-settings'] as const;

export function useUpdateMe() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: { name?: string; briefingTime?: string }) => api.patch<Me>('/me', body),
    onSuccess: (me) => {
      qc.setQueryData(meKey, me);
      void qc.invalidateQueries({ queryKey: [QUERY_ROOTS.household] });
      void qc.invalidateQueries({ queryKey: [QUERY_ROOTS.briefing] });
    },
  });
}

export function useChangePassword() {
  return useMutation({ mutationFn: (body: { currentPassword: string; newPassword: string }) => api.post<void>('/auth/password', body) });
}

/** DR-03, ADR 0013. The server deletes the account's sessions and push subscriptions too; the caller ends the local one. */
export function useDeleteAccount() {
  return useMutation({ mutationFn: (password: string) => request<void>('DELETE', '/me', { body: { password } }) });
}

export function useNotificationSettings() {
  return useQuery({ queryKey: notificationSettingsKey, queryFn: () => api.get<NotificationSettings>('/me/notification-settings') });
}

/** PUT replaces all 8 toggles; optimistic so the switch moves at once. */
export function useUpdateNotificationSettings() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (types: { type: NotificationType; enabled: boolean }[]) => api.put<NotificationSettings>('/me/notification-settings', { types }),
    onMutate: async (types) => {
      await qc.cancelQueries({ queryKey: notificationSettingsKey });
      const prev = qc.getQueryData<NotificationSettings>(notificationSettingsKey);
      if (prev) qc.setQueryData(notificationSettingsKey, { ...prev, types });
      return { prev };
    },
    onError: (_e, _v, ctx) => ctx?.prev && qc.setQueryData(notificationSettingsKey, ctx.prev),
    onSettled: () => qc.invalidateQueries({ queryKey: notificationSettingsKey }),
  });
}
