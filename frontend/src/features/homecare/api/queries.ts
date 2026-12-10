import { useMutation, useQuery, useQueryClient, type QueryKey } from '@tanstack/react-query';
import type { Chore, ChoreHistory, ChoreOccurrence, ChoreOccurrenceStatus, ChoreWrite, LocalDate } from '@/api/contract';
import { api } from '@/lib/apiClient';
import { QUERY_ROOTS } from '@/lib/queryRoots';

export interface OccurrenceFilters {
  from: LocalDate;
  to: LocalDate;
  /** `me`, `unassigned` or user ids. */
  assignee?: string[];
  status?: ChoreOccurrenceStatus[];
  category?: string[];
}

export const choreKeys = {
  all: [QUERY_ROOTS.chores] as const,
  list: () => [QUERY_ROOTS.chores, 'list'] as const,
  detail: (id: string) => [QUERY_ROOTS.chores, 'detail', id] as const,
  occurrences: (f: OccurrenceFilters) => [QUERY_ROOTS.chores, 'occurrences', f] as const,
  history: () => [QUERY_ROOTS.chores, 'history'] as const,
};

export function useChores() {
  return useQuery({ queryKey: choreKeys.list(), queryFn: () => api.get<Chore[]>('/chores') });
}

export function useChore(id: string | null) {
  return useQuery({ queryKey: choreKeys.detail(id ?? ''), queryFn: () => api.get<Chore>(`/chores/${id}`), enabled: Boolean(id) });
}

export function useChoreOccurrences(filters: OccurrenceFilters, enabled = true) {
  return useQuery({
    queryKey: choreKeys.occurrences(filters),
    queryFn: () => api.get<ChoreOccurrence[]>('/chore-occurrences', { ...filters }),
    enabled,
  });
}

export function useChoreHistory() {
  return useQuery({ queryKey: choreKeys.history(), queryFn: () => api.get<ChoreHistory>('/chores/history', { days: 30, size: 100 }) });
}

function useInvalidateChores() {
  const qc = useQueryClient();
  return () => {
    void qc.invalidateQueries({ queryKey: choreKeys.all });
    void qc.invalidateQueries({ queryKey: [QUERY_ROOTS.whatsNext] });
    void qc.invalidateQueries({ queryKey: [QUERY_ROOTS.briefing] });
  };
}

export function useCreateChore() {
  const invalidate = useInvalidateChores();
  return useMutation({ mutationFn: (body: ChoreWrite) => api.post<Chore>('/chores', body), onSuccess: invalidate });
}

export function useUpdateChore() {
  const invalidate = useInvalidateChores();
  return useMutation({
    mutationFn: ({ id, ...body }: Partial<ChoreWrite> & { id: string }) => api.patch<Chore>(`/chores/${id}`, body),
    onSuccess: invalidate,
  });
}

export function useDeleteChore() {
  const invalidate = useInvalidateChores();
  return useMutation({ mutationFn: (id: string) => api.delete<void>(`/chores/${id}`), onSuccess: invalidate });
}

function patchOccurrences(qc: ReturnType<typeof useQueryClient>, id: string, patch: Partial<ChoreOccurrence>) {
  const snapshots: [QueryKey, unknown][] = [];
  qc.getQueriesData<ChoreOccurrence[]>({ queryKey: [QUERY_ROOTS.chores, 'occurrences'] }).forEach(([key, data]) => {
    if (!data) return;
    snapshots.push([key, data]);
    qc.setQueryData(
      key,
      data.map((o) => (o.id === id ? { ...o, ...patch } : o)),
    );
  });
  return () => snapshots.forEach(([key, data]) => qc.setQueryData(key, data));
}

export function useCompleteOccurrence() {
  const qc = useQueryClient();
  const invalidate = useInvalidateChores();
  return useMutation({
    mutationFn: (id: string) => api.post<ChoreOccurrence>(`/chore-occurrences/${id}/complete`),
    onMutate: async (id) => {
      await qc.cancelQueries({ queryKey: choreKeys.all });
      return { rollback: patchOccurrences(qc, id, { status: 'DONE', isOverdue: false }) };
    },
    onError: (_e, _id, ctx) => ctx?.rollback(),
    onSettled: invalidate,
  });
}

export function useReopenOccurrence() {
  const qc = useQueryClient();
  const invalidate = useInvalidateChores();
  return useMutation({
    mutationFn: (id: string) => api.post<ChoreOccurrence>(`/chore-occurrences/${id}/reopen`),
    onMutate: async (id) => {
      await qc.cancelQueries({ queryKey: choreKeys.all });
      return { rollback: patchOccurrences(qc, id, { status: 'PENDING' }) };
    },
    onError: (_e, _id, ctx) => ctx?.rollback(),
    onSettled: invalidate,
  });
}

export function useRescheduleOccurrence() {
  const invalidate = useInvalidateChores();
  return useMutation({
    mutationFn: ({ id, dueDate }: { id: string; dueDate: LocalDate }) => api.post<ChoreOccurrence>(`/chore-occurrences/${id}/reschedule`, { dueDate }),
    onSuccess: invalidate,
  });
}
