import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import type { ActionResult, PantryItem, Quantity, ShoppingItem } from '@/api/contract';
import { api } from '@/lib/apiClient';
import { QUERY_ROOTS } from '@/lib/queryRoots';

export const shoppingKeys = {
  all: [QUERY_ROOTS.shopping] as const,
  list: () => [QUERY_ROOTS.shopping, 'list'] as const,
};

export function useShoppingItems() {
  return useQuery({ queryKey: shoppingKeys.list(), queryFn: () => api.get<ShoppingItem[]>('/shopping-items') });
}

/** Unbought count for the Kitchen tab and sidebar (DESIGN §8.3). */
export function useShoppingCount(): number {
  const { data } = useShoppingItems();
  return data?.filter((i) => !i.bought).length ?? 0;
}

export function useAddShoppingItem() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: { ingredientId?: string; customName?: string; quantity?: Quantity | null }) => api.post<ShoppingItem>('/shopping-items', body),
    onSuccess: () => qc.invalidateQueries({ queryKey: shoppingKeys.all }),
  });
}

/** Tick/untick and quantity edits update instantly and roll back on error (PRD §13.1). */
export function useUpdateShoppingItem() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ id, ...body }: { id: string; bought?: boolean; quantity?: Quantity | null }) => api.patch<ShoppingItem>(`/shopping-items/${id}`, body),
    onMutate: async ({ id, ...patch }) => {
      await qc.cancelQueries({ queryKey: shoppingKeys.list() });
      const prev = qc.getQueryData<ShoppingItem[]>(shoppingKeys.list());
      if (prev) qc.setQueryData(shoppingKeys.list(), prev.map((i) => (i.id === id ? { ...i, ...patch } : i)));
      return { prev };
    },
    onError: (_e, _v, ctx) => ctx?.prev && qc.setQueryData(shoppingKeys.list(), ctx.prev),
    onSettled: () => qc.invalidateQueries({ queryKey: shoppingKeys.all }),
  });
}

export function useDeleteShoppingItem() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (id: string) => api.delete<void>(`/shopping-items/${id}`),
    onMutate: async (id) => {
      await qc.cancelQueries({ queryKey: shoppingKeys.list() });
      const prev = qc.getQueryData<ShoppingItem[]>(shoppingKeys.list());
      if (prev) qc.setQueryData(shoppingKeys.list(), prev.filter((i) => i.id !== id));
      return { prev };
    },
    onError: (_e, _v, ctx) => ctx?.prev && qc.setQueryData(shoppingKeys.list(), ctx.prev),
    onSettled: () => qc.invalidateQueries({ queryKey: shoppingKeys.all }),
  });
}

export interface RestockLine {
  shoppingItemId: string;
  quantity: Quantity;
  expiryDate?: string | null;
}

/**
 * Done shopping (J3). Refreshes the list and the pantry itself: the response usually has no linked changes
 * (API.md §8.8), so the linked-change toast does not invalidate anything here.
 */
export function useCompleteShopping() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ items, key }: { items: RestockLine[]; key: string }) =>
      api.post<ActionResult<PantryItem[]>>('/shopping/complete', { items }, { idempotencyKey: key }),
    onSuccess: () =>
      [QUERY_ROOTS.shopping, QUERY_ROOTS.pantry, QUERY_ROOTS.recipes, QUERY_ROOTS.whatsNext, QUERY_ROOTS.briefing].forEach(
        (root) => void qc.invalidateQueries({ queryKey: [root] }),
      ),
  });
}

export function exportShoppingText() {
  return api.get<string>('/shopping/export', undefined, { text: true });
}

