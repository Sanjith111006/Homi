import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import type { Cuisine, Diet, Household, IngredientRef, RuleId, RuleSetting } from '@/api/contract';
import { api, request } from '@/lib/apiClient';
import { QUERY_ROOTS } from '@/lib/queryRoots';
import { meKey } from '@/app/providers/AuthProvider';

export const householdKeys = {
  all: [QUERY_ROOTS.household] as const,
  detail: () => [QUERY_ROOTS.household, 'detail'] as const,
  staples: () => [QUERY_ROOTS.household, 'staples'] as const,
  rules: () => [QUERY_ROOTS.household, 'rules'] as const,
};

export function useHousehold() {
  return useQuery({ queryKey: householdKeys.detail(), queryFn: () => api.get<Household>('/household'), staleTime: 60_000 });
}

/** Members for assignee pickers and filters. */
export function useMembers() {
  const { data } = useHousehold();
  return data?.members ?? [];
}

export function useUpdateHousehold() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: { name?: string; timezone?: string; dietaryPreference?: Diet | null; preferredCuisines?: Cuisine[]; version: number }) =>
      api.patch<Household>('/household', body),
    onSuccess: (data) => {
      qc.setQueryData(householdKeys.detail(), data);
      void qc.invalidateQueries({ queryKey: meKey });
      void qc.invalidateQueries({ queryKey: [QUERY_ROOTS.recipes] });
    },
  });
}

export function useRegenerateInvite() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: () => api.post<{ inviteCode: string }>('/household/invite-code/regenerate'),
    onSuccess: () => qc.invalidateQueries({ queryKey: householdKeys.detail() }),
  });
}

export function useRemoveMember() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (userId: string) => api.delete<void>(`/household/members/${userId}`),
    onSuccess: () => qc.invalidateQueries({ queryKey: householdKeys.all }),
  });
}

export function useTransferOwnership() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (userId: string) => api.post<Household>('/household/transfer-ownership', { userId }),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: householdKeys.all });
      void qc.invalidateQueries({ queryKey: meKey });
    },
  });
}

/** Leave or delete: afterwards /me has no household and the guard routes to onboarding. */
export function useLeaveHousehold() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: () => api.post<void>('/household/leave'),
    onSuccess: async () => {
      qc.removeQueries({ predicate: (q) => q.queryKey[0] !== QUERY_ROOTS.me });
      await qc.invalidateQueries({ queryKey: meKey });
    },
  });
}

export function useDeleteHousehold() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (confirmName: string) => request<void>('DELETE', '/household', { body: { confirmName } }),
    onSuccess: async () => {
      qc.removeQueries({ predicate: (q) => q.queryKey[0] !== QUERY_ROOTS.me });
      await qc.invalidateQueries({ queryKey: meKey });
    },
  });
}

export function useStaples() {
  return useQuery({ queryKey: householdKeys.staples(), queryFn: () => api.get<IngredientRef[]>('/household/pantry-staples') });
}

export function useUpdateStaples() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (ingredientIds: string[]) => api.put<IngredientRef[]>('/household/pantry-staples', { ingredientIds }),
    onSuccess: (data) => {
      qc.setQueryData(householdKeys.staples(), data);
      void qc.invalidateQueries({ queryKey: [QUERY_ROOTS.recipes] });
    },
  });
}

export function useRules(enabled: boolean) {
  return useQuery({ queryKey: householdKeys.rules(), queryFn: () => api.get<RuleSetting[]>('/household/rules'), enabled });
}

export function useUpdateRules() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (rules: { ruleId: RuleId; enabled: boolean }[]) => api.put<RuleSetting[]>('/household/rules', { rules }),
    onMutate: async (rules) => {
      const prev = qc.getQueryData<RuleSetting[]>(householdKeys.rules());
      if (prev) qc.setQueryData(householdKeys.rules(), prev.map((r) => ({ ...r, enabled: rules.find((x) => x.ruleId === r.ruleId)?.enabled ?? r.enabled })));
      return { prev };
    },
    onError: (_e, _v, ctx) => ctx?.prev && qc.setQueryData(householdKeys.rules(), ctx.prev),
    onSettled: () => qc.invalidateQueries({ queryKey: householdKeys.rules() }),
  });
}
