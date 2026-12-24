import { useToast } from '@/design-system';
import { errorMessage } from '@/lib/errors/messages';
import { useCompleteOccurrence, useReopenOccurrence } from '../api/queries';

interface ToggleOptions {
  onError?: () => void;
  onSettled?: () => void;
  onReopened?: () => void;
}

/** Ticks a chore, with "Marked done" and Undo (DESIGN §11.3). */
export function useToggleChore() {
  const toast = useToast();
  const complete = useCompleteOccurrence();
  const reopenOccurrence = useReopenOccurrence();
  const fail = (options: ToggleOptions) => (e: unknown) => {
    options.onError?.();
    toast.show({ message: errorMessage(e), tone: 'error' });
  };

  const reopen = (id: string, options: ToggleOptions = {}) => reopenOccurrence.mutate(id, { onSuccess: options.onReopened, onError: fail(options), onSettled: options.onSettled });

  const markDone = (id: string, options: ToggleOptions = {}) =>
    complete.mutate(id, {
      onSuccess: () => toast.show({ message: 'Marked done', tone: 'success', action: { label: 'Undo', isUndo: true, onAction: () => reopen(id, { onReopened: options.onReopened }) } }),
      onError: fail(options),
      onSettled: options.onSettled,
    });

  return { markDone, reopen };
}
