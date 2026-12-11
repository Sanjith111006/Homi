import { useEffect, useState } from 'react';
import type { DeviceSchedule, Weekday } from '@/api/contract';
import { Button, ChipGroup, FilterChip, SegmentedControl, Sheet, useToast } from '@/design-system';
import { FieldGroup } from '@/components/forms/FieldGroup';
import { TimeField } from '@/components/forms/pickers';
import { isApiError } from '@/lib/errors/ApiError';
import { errorMessage } from '@/lib/errors/messages';
import { WEEKDAY_CODES, WEEKDAY_LABELS } from '@/lib/format/dates';
import { useDeleteSchedule, useSaveSchedule } from '../api/queries';
import styles from './devices.module.css';

/** Add or edit a device schedule: turn on/off at a time on chosen weekdays (max 10 per device). */
export function ScheduleSheet({ deviceId, open, onOpenChange, schedule }: { deviceId: string; open: boolean; onOpenChange: (o: boolean) => void; schedule?: DeviceSchedule | null }) {
  const toast = useToast();
  const save = useSaveSchedule(deviceId);
  const del = useDeleteSchedule(deviceId);
  const [turnOn, setTurnOn] = useState(true);
  const [time, setTime] = useState<string | null>('19:00');
  const [days, setDays] = useState<Weekday[]>(WEEKDAY_CODES);
  const [errors, setErrors] = useState<{ time?: string; days?: string }>({});

  useEffect(() => {
    if (!open) return;
    setTurnOn(schedule?.turnOn ?? true);
    setTime(schedule?.timeOfDay ?? '19:00');
    setDays(schedule?.weekdays ?? WEEKDAY_CODES);
    setErrors({});
  }, [open, schedule]);

  const submit = async () => {
    const next: typeof errors = {};
    if (!time) next.time = 'Pick a time';
    if (!days.length) next.days = 'Pick at least one day';
    setErrors(next);
    if (Object.keys(next).length || !time) return;
    try {
      await save.mutateAsync({ id: schedule?.id, turnOn, timeOfDay: time, weekdays: days, active: schedule?.active ?? true });
      toast.show({ message: schedule ? 'Schedule updated' : 'Schedule added', tone: 'success' });
      onOpenChange(false);
    } catch (e) {
      toast.show({ message: !schedule && isApiError(e) && e.status === 409 && e.code !== 'STALE_VERSION' ? 'A device can have up to 10 schedules.' : errorMessage(e), tone: 'error' });
    }
  };

  return (
    <Sheet
      open={open}
      onOpenChange={onOpenChange}
      title={schedule ? 'Edit schedule' : 'Add schedule'}
      onSubmit={(e) => {
        e.preventDefault();
        void submit();
      }}
      footer={
        <Button type="submit" variant="primary" fullWidth loading={save.isPending}>
          {schedule ? 'Save schedule' : 'Add schedule'}
        </Button>
      }
    >
      <div className={styles.form}>
        <SegmentedControl<'on' | 'off'>
          label="Action"
          value={turnOn ? 'on' : 'off'}
          onChange={(v) => setTurnOn(v === 'on')}
          options={[
            { value: 'on', label: 'Turn on' },
            { value: 'off', label: 'Turn off' },
          ]}
        />
        <TimeField label="Time" value={time} onChange={setTime} optional={false} error={errors.time} />
        <FieldGroup legend="Repeat on" error={errors.days}>
          <ChipGroup label="Repeat on">
            {WEEKDAY_CODES.map((d) => (
              <FilterChip key={d} label={WEEKDAY_LABELS[d]} selected={days.includes(d)} onToggle={() => setDays((s) => (s.includes(d) ? s.filter((x) => x !== d) : [...s, d]))} />
            ))}
          </ChipGroup>
        </FieldGroup>
        {schedule ? (
          <div>
            <Button
              type="button"
              variant="dangerGhost"
              loading={del.isPending}
              onClick={() =>
                del.mutate(schedule.id, {
                  onSuccess: () => {
                    toast.show({ message: 'Schedule deleted', tone: 'success' });
                    onOpenChange(false);
                  },
                  onError: (e) => toast.show({ message: errorMessage(e), tone: 'error' }),
                })
              }
            >
              Delete schedule
            </Button>
          </div>
        ) : null}
      </div>
    </Sheet>
  );
}
