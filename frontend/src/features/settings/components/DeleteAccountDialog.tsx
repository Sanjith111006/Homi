import { useState } from 'react';
import { ConfirmDialog, PasswordField, useToast } from '@/design-system';
import { useAuth, useMe } from '@/app/providers/AuthProvider';
import { isApiError } from '@/lib/errors/ApiError';
import { errorMessage } from '@/lib/errors/messages';
import { useDeleteAccount } from '../api/queries';

function deleteError(err: unknown): string {
  return isApiError(err) && err.fieldErrors.some((f) => f.field === 'password') ? "That password isn't right" : errorMessage(err);
}

/** Deletes the signed-in account after the password is typed (DR-03, ADR 0013). Success lands on the login page. */
export function DeleteAccountDialog({ open, onOpenChange }: { open: boolean; onOpenChange: (open: boolean) => void }) {
  const me = useMe();
  const { endSession } = useAuth();
  const toast = useToast();
  const del = useDeleteAccount();
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string>();
  const change = (next: boolean) => {
    if (!next) {
      setPassword('');
      setError(undefined);
    }
    onOpenChange(next);
  };

  const description = !me.household
    ? "Your account and everything in it is deleted. This can't be undone."
    : me.role === 'OWNER'
      ? `Your tasks, wardrobe and notifications are deleted. You're the only member, so ${me.household.name} is deleted too, with its pantry, recipes, chores and devices. This can't be undone.`
      : `Your tasks, wardrobe and notifications are deleted. Things you added to ${me.household.name} stay, shown as added by "Former member". This can't be undone.`;

  return (
    <ConfirmDialog
      open={open}
      onOpenChange={change}
      title="Delete your account?"
      description={description}
      confirmLabel="Delete account"
      tone="danger"
      loading={del.isPending}
      confirmDisabled={!password}
      onConfirm={() =>
        del.mutate(password, {
          onSuccess: () => {
            toast.show({ message: 'Your account was deleted', tone: 'success' });
            endSession();
          },
          onError: (err) => setError(deleteError(err)),
        })
      }
    >
      <PasswordField
        label="Your password"
        autoComplete="current-password"
        value={password}
        onChange={(e) => {
          setPassword(e.target.value);
          setError(undefined);
        }}
        error={error}
      />
    </ConfirmDialog>
  );
}
