import { useCallback } from 'react';
import { useQueryClient } from '@tanstack/react-query';
import type { Suggestion } from '@/api/contract';
import { useToast } from '@/design-system';
import { request } from '../apiClient';
import { errorMessage } from '../errors/messages';
import { newId } from '../ids';
import { QUERY_ROOTS } from '../queryRoots';

const ACCEPT_LABELS: Partial<Record<Suggestion['type'], string>> = {
  NEXT_STEP_REMINDER: 'Remind me',
  IRON_OUTFIT: 'Add task',
};

const ACCEPTED_MESSAGES: Partial<Record<Suggestion['type'], string>> = {
  NEXT_STEP_REMINDER: 'Reminder set',
  IRON_OUTFIT: 'Task added',
};

/** Whether these suggestions show a toast; the others open their own sheets. */
export function hasSuggestionToast(suggestions: Suggestion[]): boolean {
  return suggestions.some((s) => ACCEPT_LABELS[s.type]);
}

/**
 * Rules that need the user's OK (R7, R10) come back as suggestions (API.md §7.2).
 * Shows each as a toast with one accept action that replays the server-provided request.
 * UPDATE_PANTRY and RESCHEDULE open their own sheets, so callers handle them.
 */
export function useSuggestionToasts() {
  const toast = useToast();
  const qc = useQueryClient();
  return useCallback(
    (suggestions: Suggestion[]) => {
      const s = suggestions.find((x) => ACCEPT_LABELS[x.type]);
      if (!s) return;
      toast.show({
        message: s.message,
        tone: 'info',
        duration: 10_000,
        action: {
          label: ACCEPT_LABELS[s.type] ?? 'Yes',
          onAction: async () => {
            try {
              await request(s.acceptAction.method, s.acceptAction.path, { body: s.acceptAction.body, idempotencyKey: newId() });
              void qc.invalidateQueries({ queryKey: [QUERY_ROOTS.tasks] });
              toast.show({ message: ACCEPTED_MESSAGES[s.type] ?? 'Done', tone: 'success' });
            } catch (error) {
              toast.show({ message: errorMessage(error), tone: 'error' });
            }
          },
        },
      });
    },
    [qc, toast],
  );
}
