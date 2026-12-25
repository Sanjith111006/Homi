import { useCallback } from 'react';
import { useQueryClient } from '@tanstack/react-query';
import { Archive, CalendarCheck, ChefHat, Link2, Shirt, ShoppingBasket, type LucideIcon } from 'lucide-react';
import type { ActionResult, ChangeModule } from '@/api/contract';
import { useToast } from '@/design-system';
import { api } from '../apiClient';
import { newId } from '../ids';
import { errorMessage } from '../errors/messages';
import { MODULE_ROOTS, QUERY_ROOTS } from '../queryRoots';
import { rememberUndo } from './recentUndo';

const MODULE_ICONS: Record<ChangeModule, LucideIcon> = {
  TASKS: CalendarCheck,
  PANTRY: Archive,
  RECIPES: ChefHat,
  SHOPPING: ShoppingBasket,
  WARDROBE: Shirt,
};

/** A module the UI does not know yet (the spec types `module` as a string) still gets an icon. */
function moduleIcon(module: string): LucideIcon {
  return module in MODULE_ICONS ? MODULE_ICONS[module as ChangeModule] : Link2;
}

/**
 * Shows the outcome of an ActionResult (API.md §7.2):
 * - linked changes → the linked-change toast with one Undo (DESIGN §7.13)
 * - warnings → info toast (API.md §14.3)
 * and invalidates every affected module's cache.
 */
export function useActionResult() {
  const toast = useToast();
  const queryClient = useQueryClient();

  const invalidateModules = useCallback(
    (modules: string[]) => {
      const roots = new Set<string>();
      modules.forEach((m) => (MODULE_ROOTS[m] ?? []).forEach((r) => roots.add(r)));
      roots.forEach((root) => queryClient.invalidateQueries({ queryKey: [root] }));
    },
    [queryClient],
  );

  const undo = useCallback(
    async (batchId: string) => {
      try {
        await api.post(`/action-batches/${batchId}/undo`, undefined, { idempotencyKey: newId() });
        // Undoing runs rules too: stock that drops to nothing goes back on the shopping list. So refresh every module.
        invalidateModules(Object.keys(MODULE_ROOTS));
        toast.show({ message: 'Changes undone', tone: 'success' });
      } catch (error) {
        toast.show({ message: errorMessage(error), tone: 'error' });
      }
    },
    [invalidateModules, toast],
  );

  return useCallback(
    <T,>(result: ActionResult<T>, successMessage: string, options: { undoable?: boolean; /** Items whose overflow menu also offers Undo for 30 s (DESIGN §13.2). */ itemIds?: string[] } = {}) => {
      const linked = result.linkedChanges;
      if (linked && linked.changes.length > 0) {
        const modules = Array.from(new Set(linked.changes.map((c) => c.module)));
        invalidateModules(modules);
        const runUndo = () => void undo(linked.actionBatchId);
        const forget = options.undoable === false ? undefined : rememberUndo(options.itemIds ?? [], runUndo);
        toast.show({
          message: successMessage,
          lines: linked.changes.map((c) => ({ icon: moduleIcon(c.module), text: c.summary })),
          action: options.undoable === false ? undefined : { label: 'Undo', isUndo: true, onAction: () => { forget?.(); runUndo(); } },
        });
      } else if (result.warnings.length > 0) {
        toast.show({ message: result.warnings.map((w) => w.message).join(' '), tone: 'info', duration: 6000 });
      } else {
        toast.show({ message: successMessage, tone: 'success' });
      }
      queryClient.invalidateQueries({ queryKey: [QUERY_ROOTS.whatsNext] });
      return result;
    },
    [invalidateModules, queryClient, toast, undo],
  );
}
