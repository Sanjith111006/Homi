import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import type { ActionResult, Ingredient, IngredientCategory, PantryItem, PantryLogEntry, Quantity, StorageLocation, Unit } from '@/api/contract';
import { api } from '@/lib/apiClient';
import { useDebouncedValue } from '@/lib/hooks/useDebouncedValue';
import { usePagedList } from '@/lib/hooks/usePagedList';
import { QUERY_ROOTS } from '@/lib/queryRoots';

export interface PantryFilters {
  q?: string;
  status?: string[];
  location?: string[];
  category?: string[];
}

export const pantryKeys = {
  all: [QUERY_ROOTS.pantry] as const,
  list: (f: PantryFilters) => [QUERY_ROOTS.pantry, 'list', f] as const,
  detail: (id: string) => [QUERY_ROOTS.pantry, 'detail', id] as const,
  log: (id: string) => [QUERY_ROOTS.pantry, 'log', id] as const,
};

export const ingredientKeys = {
  search: (q: string) => [QUERY_ROOTS.ingredients, 'search', q] as const,
};

export function usePantryItems(filters: PantryFilters = {}) {
  return usePagedList<PantryItem>(pantryKeys.list(filters), '/pantry-items', { ...filters });
}

/** Who changed the amount and why (FR-PAN-08), newest first. */
export function usePantryLog(id: string | null) {
  return usePagedList<PantryLogEntry>(pantryKeys.log(id ?? ''), `/pantry-items/${id}/log`, {}, { enabled: Boolean(id), size: 10 });
}

/** Ingredient autocomplete (FR-PAN-02). */
export function useIngredientSearch(q: string) {
  const term = useDebouncedValue(q.trim());
  return useQuery({
    queryKey: ingredientKeys.search(term.toLowerCase()),
    queryFn: () => api.get<Ingredient[]>('/ingredients', { q: term, limit: 6 }),
    enabled: term.length >= 1,
    staleTime: 5 * 60_000,
    placeholderData: keepPreviousData,
  });
}

export function useCreateIngredient() {
  return useMutation({
    mutationFn: (body: { name: string; category: IngredientCategory; canonicalUnit: Unit }) => api.post<Ingredient>('/ingredients', body),
  });
}

/**
 * After any pantry change. Shopping is included because rule R1 adds low-stock items to the list, and the API does
 * not always report that as a linked change.
 */
function useInvalidatePantry() {
  const qc = useQueryClient();
  return () => {
    void qc.invalidateQueries({ queryKey: pantryKeys.all });
    void qc.invalidateQueries({ queryKey: [QUERY_ROOTS.shopping] });
    void qc.invalidateQueries({ queryKey: [QUERY_ROOTS.recipes] });
    void qc.invalidateQueries({ queryKey: [QUERY_ROOTS.whatsNext] });
    void qc.invalidateQueries({ queryKey: [QUERY_ROOTS.briefing] });
  };
}

export function useAddPantryItem() {
  const invalidate = useInvalidatePantry();
  return useMutation({
    mutationFn: (body: { ingredientId: string; quantity: Quantity; expiryDate?: string | null; lowStockThreshold?: number; storageLocation?: StorageLocation | null }) =>
      api.post<PantryItem>('/pantry-items', body),
    onSuccess: invalidate,
  });
}

export function useUpdatePantryItem() {
  const invalidate = useInvalidatePantry();
  return useMutation({
    mutationFn: ({ id, ...body }: { id: string; lowStockThreshold?: number; storageLocation?: StorageLocation | null }) => api.patch<PantryItem>(`/pantry-items/${id}`, body),
    onSuccess: invalidate,
  });
}

export function useDeletePantryItem() {
  const invalidate = useInvalidatePantry();
  return useMutation({ mutationFn: (id: string) => api.delete<void>(`/pantry-items/${id}`), onSuccess: invalidate });
}

/** Stepper deltas (already debounced by the caller) and "Used it all". */
export function useAdjustPantry() {
  const invalidate = useInvalidatePantry();
  return useMutation({
    mutationFn: ({ id, ...body }: { id: string; delta?: number; setToZero?: boolean }) => api.post<ActionResult<PantryItem>>(`/pantry-items/${id}/adjust`, body),
    onSettled: invalidate,
  });
}

export function useDiscardBatch() {
  const invalidate = useInvalidatePantry();
  return useMutation({ mutationFn: (batchId: string) => api.post<ActionResult<PantryItem>>(`/pantry-batches/${batchId}/discard`), onSettled: invalidate });
}

export function useKeepBatch() {
  const invalidate = useInvalidatePantry();
  return useMutation({ mutationFn: (batchId: string) => api.post<PantryItem>(`/pantry-batches/${batchId}/keep`), onSettled: invalidate });
}
