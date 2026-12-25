import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import type { ActionResult, ApiWarning, DeductionPreview, LocalDate, MealPlan, Quantity, Recipe, RecipeCard, RecipeWrite } from '@/api/contract';
import { api } from '@/lib/apiClient';
import { mapPaged, usePagedList, type PagedData } from '@/lib/hooks/usePagedList';
import { QUERY_ROOTS } from '@/lib/queryRoots';

export interface RecipeFilters {
  mealType?: string;
  diet?: string;
  cuisine?: string[];
  maxPrepMinutes?: number;
  difficulty?: string[];
  favouritesOnly?: boolean;
  usesIngredientId?: string;
  q?: string;
  showAll?: boolean;
}

export const recipeKeys = {
  all: [QUERY_ROOTS.recipes] as const,
  list: (f: RecipeFilters) => [QUERY_ROOTS.recipes, 'list', f] as const,
  detail: (id: string, servings?: number) => [QUERY_ROOTS.recipes, 'detail', id, servings ?? null] as const,
};

export const mealPlanKeys = {
  all: [QUERY_ROOTS.mealPlans] as const,
  range: (from: LocalDate, to: LocalDate) => [QUERY_ROOTS.mealPlans, 'range', from, to] as const,
  preview: (id: string) => [QUERY_ROOTS.mealPlans, 'preview', id] as const,
};

export function useRecipes(filters: RecipeFilters) {
  return usePagedList<RecipeCard>(recipeKeys.list(filters), '/recipes', { ...filters });
}

export function useRecipe(id: string, servings?: number) {
  return useQuery({
    queryKey: recipeKeys.detail(id, servings),
    queryFn: () => api.get<Recipe>(`/recipes/${id}`, { servings }),
    placeholderData: keepPreviousData,
    enabled: Boolean(id),
  });
}

export function useFavourite() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ id, favourite }: { id: string; favourite: boolean }) =>
      favourite ? api.put<void>(`/recipes/${id}/favourite`) : api.delete<void>(`/recipes/${id}/favourite`),
    onMutate: async ({ id, favourite }) => {
      await qc.cancelQueries({ queryKey: recipeKeys.all });
      const snapshots = qc.getQueriesData<Recipe | PagedData<RecipeCard>>({ queryKey: recipeKeys.all });
      snapshots.forEach(([key, data]) => {
        if (!data) return;
        if ('pages' in data) qc.setQueryData(key, mapPaged(data, (r) => (r.id === id ? { ...r, isFavourite: favourite } : r)));
        else if (data.id === id) qc.setQueryData(key, { ...data, isFavourite: favourite });
      });
      return { snapshots };
    },
    onError: (_e, _v, ctx) => ctx?.snapshots.forEach(([key, data]) => qc.setQueryData(key, data)),
    onSettled: () => qc.invalidateQueries({ queryKey: recipeKeys.all }),
  });
}

function useInvalidateMeals() {
  const qc = useQueryClient();
  return () =>
    [QUERY_ROOTS.mealPlans, QUERY_ROOTS.recipes, QUERY_ROOTS.tasks, QUERY_ROOTS.shopping, QUERY_ROOTS.pantry, QUERY_ROOTS.whatsNext, QUERY_ROOTS.briefing].forEach(
      (root) => void qc.invalidateQueries({ queryKey: [root] }),
    );
}

/** Cook this (J2): one call creates the meal plan, shopping additions and cooking task. */
export function useCookRecipe() {
  const invalidate = useInvalidateMeals();
  return useMutation({
    onSuccess: invalidate,
    mutationFn: ({ id, key, ...body }: { id: string; key: string; plannedDate: LocalDate; plannedTime: string; servings: number }) =>
      api.post<ActionResult<MealPlan>>(`/recipes/${id}/cook`, body, { idempotencyKey: key }),
  });
}

export function useCreateRecipe() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: RecipeWrite) => api.post<Recipe>('/recipes', body),
    onSuccess: () => qc.invalidateQueries({ queryKey: recipeKeys.all }),
  });
}

export function useUpdateRecipe() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ id, ...body }: RecipeWrite & { id: string; version: number }) => api.patch<Recipe>(`/recipes/${id}`, body),
    onSuccess: () => qc.invalidateQueries({ queryKey: recipeKeys.all }),
  });
}

/** The photo is uploaded after the recipe itself, so a failed upload never loses the recipe (API.md §8.7). */
export function useUploadRecipePhoto() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ id, file }: { id: string; file: File }) => {
      const form = new FormData();
      form.append('file', file);
      return api.put<Recipe & { warnings: ApiWarning[] }>(`/recipes/${id}/photo`, form);
    },
    onSettled: () => qc.invalidateQueries({ queryKey: recipeKeys.all }),
  });
}

export function useRemoveRecipePhoto() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (id: string) => api.delete<Recipe>(`/recipes/${id}/photo`),
    onSettled: () => qc.invalidateQueries({ queryKey: recipeKeys.all }),
  });
}

/** Can also cancel the recipe's planned meals, with their cooking tasks and shopping items. */
export function useDeleteRecipe() {
  const invalidate = useInvalidateMeals();
  return useMutation({
    mutationFn: ({ id, cancelPlannedMeals }: { id: string; cancelPlannedMeals?: boolean }) => api.delete<void>(`/recipes/${id}`, { cancelPlannedMeals }),
    onSuccess: invalidate,
  });
}

export function useMealPlans(from: LocalDate, to: LocalDate) {
  return useQuery({ queryKey: mealPlanKeys.range(from, to), queryFn: () => api.get<MealPlan[]>('/meal-plans', { from, to }) });
}

export function useCancelMeal() {
  const invalidate = useInvalidateMeals();
  return useMutation({
    onSuccess: invalidate,
    mutationFn: ({ id, key }: { id: string; key: string }) => api.post<ActionResult<MealPlan>>(`/meal-plans/${id}/cancel`, undefined, { idempotencyKey: key }),
  });
}

export function useDeductionPreview(mealPlanId: string | null) {
  return useQuery({
    queryKey: mealPlanKeys.preview(mealPlanId ?? ''),
    queryFn: () => api.get<DeductionPreview>(`/meal-plans/${mealPlanId}/deduction-preview`),
    enabled: Boolean(mealPlanId),
    staleTime: 0,
  });
}

export function useConfirmCooked() {
  const invalidate = useInvalidateMeals();
  return useMutation({
    onSuccess: invalidate,
    mutationFn: ({ id, key, deductions }: { id: string; key: string; deductions: { ingredientId: string; quantity: Quantity }[] }) =>
      api.post<ActionResult<MealPlan>>(`/meal-plans/${id}/cook-confirmation`, { deductions }, { idempotencyKey: key }),
  });
}
