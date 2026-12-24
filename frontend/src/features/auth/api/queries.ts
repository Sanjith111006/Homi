import { useMutation } from '@tanstack/react-query';
import type { ConfirmPasswordResetRequest, PasswordResetRequest } from '@/api/contract';
import { api } from '@/lib/apiClient';

/** Always 202, whether or not the account exists (API.md §8.1), so the UI must not say which. */
export function useRequestPasswordReset() {
  return useMutation({ mutationFn: (body: PasswordResetRequest) => api.post<void>('/auth/password-reset/request', body) });
}

/** Sets the new password and ends every session of that account. The token goes in the body, never the URL. */
export function useConfirmPasswordReset() {
  return useMutation({ mutationFn: (body: ConfirmPasswordResetRequest) => api.post<void>('/auth/password-reset/confirm', body) });
}
