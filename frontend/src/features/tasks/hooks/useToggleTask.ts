import { useState } from 'react';
import { useToast } from '@/design-system';
import { useActionResult } from '@/lib/actions/useActionResult';
import { hasSuggestionToast, useSuggestionToasts } from '@/lib/actions/useSuggestions';
import { errorMessage } from '@/lib/errors/messages';
import { useCompleteTask, useReopenTask } from '../api/queries';

interface ToggleOptions {
  /** The cooking task's meal, for "Update pantry?" (R4). */
  mealPlanId?: string | null;
  onError?: () => void;
  onSettled?: () => void;
  /** After Undo, e.g. to highlight the restored row. */
  onReopened?: () => void;
}

/**
 * Ticks a task or step everywhere it can be ticked (DESIGN §11.3). One toast at a time (DESIGN §7.19), so the most
 * useful one wins: a suggestion, then linked changes or warnings, then "Marked done" with Undo.
 */
export function useToggleTask() {
  const toast = useToast();
  const showResult = useActionResult();
  const showSuggestions = useSuggestionToasts();
  const complete = useCompleteTask();
  const reopenTask = useReopenTask();
  const [cookedMealPlanId, setCookedMealPlanId] = useState<string | null>(null);

  const reopen = (id: string, options: ToggleOptions = {}) =>
    reopenTask.mutate(id, {
      onSuccess: options.onReopened,
      onError: (e) => {
        options.onError?.();
        toast.show({ message: errorMessage(e), tone: 'error' });
      },
      onSettled: options.onSettled,
    });

  const markDone = (id: string, options: ToggleOptions = {}) =>
    complete.mutate(id, {
      onSuccess: (result) => {
        const mealPlanId = options.mealPlanId ?? result.data.mealPlanId;
        const asksPantry = Boolean(mealPlanId) && result.suggestions.some((s) => s.type === 'UPDATE_PANTRY');
        const linked = Boolean(result.linkedChanges) || result.warnings.length > 0;
        if (linked) showResult(result, 'Marked done', { itemIds: [id] });
        if (hasSuggestionToast(result.suggestions)) showSuggestions(result.suggestions);
        else if (!linked && !asksPantry) toast.show({ message: 'Marked done', tone: 'success', action: { label: 'Undo', isUndo: true, onAction: () => reopen(id, { onReopened: options.onReopened }) } });
        if (asksPantry && mealPlanId) setCookedMealPlanId(mealPlanId);
      },
      onError: (e) => {
        options.onError?.();
        toast.show({ message: errorMessage(e), tone: 'error' });
      },
      onSettled: options.onSettled,
    });

  return { markDone, reopen, completing: complete.isPending, reopening: reopenTask.isPending, cookedMealPlanId, closeCooked: () => setCookedMealPlanId(null) };
}
