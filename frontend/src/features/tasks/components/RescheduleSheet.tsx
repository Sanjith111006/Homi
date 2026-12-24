import { useRef } from 'react';
import { CalendarDays, Clock, Sunrise } from 'lucide-react';
import type { Task } from '@/api/contract';
import { InlineError, Sheet, SkeletonRows, useToast } from '@/design-system';
import { useToday } from '@/app/hooks/useToday';
import { addDays, formatShortDate } from '@/lib/format/dates';
import { errorMessage } from '@/lib/errors/messages';
import { formatTime } from '@/lib/format/time';
import { useRescheduleOptions, useRescheduleTask } from '../api/queries';
import styles from '@/components/options.module.css';

/** J8 / R8: reschedule a missed task — Later today, Tomorrow or a picked date. */
export function RescheduleSheet({ task, onClose }: { task: Task | null; onClose: () => void }) {
  const today = useToday();
  const toast = useToast();
  const options = useRescheduleOptions(task?.id ?? null);
  const laterToday = options.data?.laterToday;
  const reschedule = useRescheduleTask();
  const pickerRef = useRef<HTMLInputElement>(null);

  const move = async (dueDate: string, dueTime: string | null) => {
    if (!task) return;
    try {
      await reschedule.mutateAsync({ id: task.id, dueDate, dueTime });
      toast.show({ message: `Moved to ${dueDate === today ? 'later today' : formatShortDate(dueDate)}`, tone: 'success' });
      onClose();
    } catch (error) {
      toast.show({ message: errorMessage(error), tone: 'error' });
    }
  };

  return (
    <Sheet open={Boolean(task)} onOpenChange={(o) => !o && onClose()} title="Reschedule" description={task ? `When should you do “${task.title}”?` : undefined}>
      {options.isPending ? (
        <SkeletonRows count={3} leading={false} />
      ) : (
        <div className={styles.optionList}>
          {options.error ? <InlineError message="Couldn't load suggested times." onRetry={() => void options.refetch()} /> : null}
          {laterToday ? (
            <button type="button" className={styles.option} disabled={reschedule.isPending} onClick={() => void move(laterToday.dueDate, laterToday.dueTime)}>
              <span className={styles.metaIcon}>
                <Clock size={20} strokeWidth={1.75} aria-hidden /> Later today
              </span>
              <span className={styles.optionMeta}>{formatTime(laterToday.dueTime)}</span>
            </button>
          ) : null}
          {options.data ? (
            <button type="button" className={styles.option} disabled={reschedule.isPending} onClick={() => void move(options.data.tomorrow.dueDate, options.data.tomorrow.dueTime)}>
              <span className={styles.metaIcon}>
                <Sunrise size={20} strokeWidth={1.75} aria-hidden /> Tomorrow
              </span>
              <span className={styles.optionMeta}>{options.data.tomorrow.dueTime ? formatTime(options.data.tomorrow.dueTime) : 'Anytime'}</span>
            </button>
          ) : null}
          <button
            type="button"
            className={styles.option}
            onClick={() => {
              const el = pickerRef.current;
              if (el && typeof el.showPicker === 'function') el.showPicker();
              else el?.focus();
            }}
          >
            <span className={styles.metaIcon}>
              <CalendarDays size={20} strokeWidth={1.75} aria-hidden /> Pick a date
            </span>
          </button>
          <input
            ref={pickerRef}
            type="date"
            className="visually-hidden"
            tabIndex={-1}
            aria-hidden
            min={today}
            max={addDays(today, 365)}
            onChange={(e) => e.target.value && void move(e.target.value, task?.dueTime ?? null)}
          />
        </div>
      )}
    </Sheet>
  );
}
