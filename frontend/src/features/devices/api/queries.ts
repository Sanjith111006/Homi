import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import type { Device, DeviceLogEntry, DeviceSchedule, DeviceType, Weekday } from '@/api/contract';
import { api } from '@/lib/apiClient';
import { usePagedList } from '@/lib/hooks/usePagedList';
import { QUERY_ROOTS } from '@/lib/queryRoots';

export const deviceKeys = {
  all: [QUERY_ROOTS.devices] as const,
  list: () => [QUERY_ROOTS.devices, 'list'] as const,
  schedules: (id: string) => [QUERY_ROOTS.devices, 'schedules', id] as const,
  log: (id: string) => [QUERY_ROOTS.devices, 'log', id] as const,
};

export function useDevices() {
  return useQuery({ queryKey: deviceKeys.list(), queryFn: () => api.get<Device[]>('/devices') });
}

/** The API has no single-device GET; detail reads from the list. */
export function useDevice(id: string) {
  const q = useDevices();
  return { ...q, device: q.data?.find((d) => d.id === id) };
}

export function useAddDevice() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: { name: string; type: DeviceType; room: string }) => api.post<Device>('/devices', body),
    onSuccess: () => qc.invalidateQueries({ queryKey: deviceKeys.all }),
  });
}

export function useUpdateDevice() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ id, ...body }: { id: string; name?: string; room?: string }) => api.patch<Device>(`/devices/${id}`, body),
    onSuccess: () => qc.invalidateQueries({ queryKey: deviceKeys.all }),
  });
}

export function useDeleteDevice() {
  const qc = useQueryClient();
  return useMutation({ mutationFn: (id: string) => api.delete<void>(`/devices/${id}`), onSuccess: () => qc.invalidateQueries({ queryKey: deviceKeys.all }) });
}

/** On/off is optimistic and rolls back on error. */
export function useSetDeviceState() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ id, isOn }: { id: string; isOn: boolean }) => api.post<Device>(`/devices/${id}/state`, { isOn }),
    onMutate: async ({ id, isOn }) => {
      await qc.cancelQueries({ queryKey: deviceKeys.list() });
      const prev = qc.getQueryData<Device[]>(deviceKeys.list());
      if (prev) qc.setQueryData(deviceKeys.list(), prev.map((d) => (d.id === id ? { ...d, isOn } : d)));
      return { prev };
    },
    onError: (_e, _v, ctx) => ctx?.prev && qc.setQueryData(deviceKeys.list(), ctx.prev),
    onSettled: () => qc.invalidateQueries({ queryKey: deviceKeys.all }),
  });
}

export function useSchedules(id: string) {
  return useQuery({ queryKey: deviceKeys.schedules(id), queryFn: () => api.get<DeviceSchedule[]>(`/devices/${id}/schedules`) });
}

export function useDeviceLog(id: string) {
  return usePagedList<DeviceLogEntry>(deviceKeys.log(id), `/devices/${id}/log`, {}, { size: 20 });
}

export interface ScheduleWrite {
  turnOn: boolean;
  timeOfDay: string;
  weekdays: Weekday[];
  active: boolean;
}

export function useSaveSchedule(deviceId: string) {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ id, ...body }: ScheduleWrite & { id?: string }) => (id ? api.patch<DeviceSchedule>(`/device-schedules/${id}`, body) : api.post<DeviceSchedule>(`/devices/${deviceId}/schedules`, body)),
    onSuccess: () => qc.invalidateQueries({ queryKey: deviceKeys.schedules(deviceId) }),
  });
}

export function useToggleSchedule(deviceId: string) {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ id, active }: { id: string; active: boolean }) => api.patch<DeviceSchedule>(`/device-schedules/${id}`, { active }),
    onSuccess: () => qc.invalidateQueries({ queryKey: deviceKeys.schedules(deviceId) }),
  });
}

export function useDeleteSchedule(deviceId: string) {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (id: string) => api.delete<void>(`/device-schedules/${id}`),
    onSuccess: () => qc.invalidateQueries({ queryKey: deviceKeys.schedules(deviceId) }),
  });
}
