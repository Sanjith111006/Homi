import { useMutation, useQuery, useQueryClient, type QueryKey } from '@tanstack/react-query';
import type { ActionResult, LocalDate, LocalTime, RescheduleOptions, Task, TaskTemplate, TaskWrite } from '@/api/contract';
import { api } from '@/lib/apiClient';
import { todayISO } from '@/lib/format/dates';
import { QUERY_ROOTS } from '@/lib/queryRoots';

export const taskKeys = {
  all: [QUERY_ROOTS.tasks] as const,
  day: (date: LocalDate) => [QUERY_ROOTS.tasks, 'day', date] as const,
  detail: (id: string) => [QUERY_ROOTS.tasks, 'detail', id] as const,
  templates: () => [QUERY_ROOTS.tasks, 'templates'] as const,
  reschedule: (id: string) => [QUERY_ROOTS.tasks, 'reschedule-options', id] as const,
};

export function useDayTasks(date: LocalDate) {
  return useQuery({ queryKey: taskKeys.day(date), queryFn: () => api.get<Task[]>('/tasks', { date }) });
}

/** Danger dot on the My Day tab (DESIGN §8.2). */
export function useHasOverdueToday(): boolean {
  const { data } = useDayTasks(todayISO());
  return Boolean(data?.some((t) => t.isOverdue && t.status === 'PENDING'));
}

export function useTask(id: string) {
  return useQuery({ queryKey: taskKeys.detail(id), queryFn: () => api.get<Task>(`/tasks/${id}`) });
}

export function useTemplates(enabled = true) {
  return useQuery({ queryKey: taskKeys.templates(), queryFn: () => api.get<TaskTemplate[]>('/task-templates'), staleTime: 10 * 60_000, enabled });
}

function useInvalidateTasks() {
  const qc = useQueryClient();
  return () => {
    void qc.invalidateQueries({ queryKey: taskKeys.all });
    void qc.invalidateQueries({ queryKey: [QUERY_ROOTS.whatsNext] });
    void qc.invalidateQueries({ queryKey: [QUERY_ROOTS.briefing] });
  };
}

export function useCreateTask() {
  const invalidate = useInvalidateTasks();
  return useMutation({ mutationFn: (body: TaskWrite) => api.post<Task>('/tasks', body), onSuccess: invalidate });
}

export function useCreateFromTemplate() {
  const invalidate = useInvalidateTasks();
  return useMutation({
    mutationFn: (body: { templateId: string; dueDate: LocalDate; dueTime: LocalTime | null; reminderOffsetMinutes?: number | null }) =>
      api.post<Task>('/tasks/from-template', body),
    onSuccess: invalidate,
  });
}

export function useUpdateTask() {
  const invalidate = useInvalidateTasks();
  return useMutation({
    mutationFn: ({ id, scope, ...body }: TaskWrite & { id: string; scope?: 'THIS' | 'FUTURE' }) => api.patch<Task>(`/tasks/${id}`, { ...body, scope }),
    onSuccess: invalidate,
  });
}

export function useDeleteTask() {
  const invalidate = useInvalidateTasks();
  return useMutation({
    mutationFn: ({ id, scope }: { id: string; scope?: 'THIS' | 'SERIES' }) => api.delete<void>(`/tasks/${id}`, { scope }),
    onSuccess: invalidate,
  });
}

/** Set the status of a task or step in every cached copy (day lists and detail) for optimistic ticks. */
function patchTaskCaches(qc: ReturnType<typeof useQueryClient>, id: string, status: 'DONE' | 'PENDING') {
  const snapshots: [QueryKey, unknown][] = [];
  const apply = (t: Task): Task => {
    if (t.id === id) return { ...t, status, isOverdue: status === 'DONE' ? false : t.isOverdue };
    if (!t.steps.some((s) => s.id === id)) return t;
    const steps = t.steps.map((s) => (s.id === id ? { ...s, status } : s));
    const done = steps.filter((s) => s.status === 'DONE').length;
    return { ...t, steps, stepProgress: { done, total: steps.length } };
  };
  qc.getQueriesData<Task[] | Task>({ queryKey: taskKeys.all }).forEach(([key, data]) => {
    if (!data || !(Array.isArray(data) || 'steps' in data)) return;
    snapshots.push([key, data]);
    qc.setQueryData(key, Array.isArray(data) ? data.map(apply) : apply(data));
  });
  return () => snapshots.forEach(([key, data]) => qc.setQueryData(key, data));
}

/** Completes a task or a step. Optimistic; rolls back with an error toast on failure (PRD §13.1). */
export function useCompleteTask() {
  const qc = useQueryClient();
  const invalidate = useInvalidateTasks();
  return useMutation({
    mutationFn: (id: string) => api.post<ActionResult<Task>>(`/tasks/${id}/complete`),
    onMutate: async (id) => {
      await qc.cancelQueries({ queryKey: taskKeys.all });
      return { rollback: patchTaskCaches(qc, id, 'DONE') };
    },
    onError: (_e, _id, ctx) => ctx?.rollback(),
    onSettled: invalidate,
  });
}

export function useReopenTask() {
  const qc = useQueryClient();
  const invalidate = useInvalidateTasks();
  return useMutation({
    mutationFn: (id: string) => api.post<Task>(`/tasks/${id}/reopen`),
    onMutate: async (id) => {
      await qc.cancelQueries({ queryKey: taskKeys.all });
      return { rollback: patchTaskCaches(qc, id, 'PENDING') };
    },
    onError: (_e, _id, ctx) => ctx?.rollback(),
    onSettled: invalidate,
  });
}

export function useRescheduleOptions(id: string | null) {
  return useQuery({
    queryKey: taskKeys.reschedule(id ?? ''),
    queryFn: () => api.get<RescheduleOptions>(`/tasks/${id}/reschedule-options`),
    enabled: Boolean(id),
  });
}

export function useRescheduleTask() {
  const invalidate = useInvalidateTasks();
  return useMutation({
    mutationFn: ({ id, dueDate, dueTime }: { id: string; dueDate: LocalDate; dueTime: LocalTime | null }) =>
      api.post<Task>(`/tasks/${id}/reschedule`, { dueDate, dueTime }),
    onSuccess: invalidate,
  });
}
