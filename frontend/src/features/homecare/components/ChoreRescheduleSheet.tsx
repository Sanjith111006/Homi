import { useRef } from 'react';
import { CalendarDays, Sunrise, Sun } from 'lucide-react';
import type { ChoreOccurrence } from '@/api/contract';
import { Sheet, useToast } from '@/design-system';
import { useToday } from '@/app/hooks/useToday';
import { addDays, formatRelativeDate } from '@/lib/format/dates';
import { errorMessage } from '@/lib/errors/messages';
import { useRescheduleOccurrence } from '../api/queries';
import styles from '@/components/options.module.css';

/** R11 / J5: move a missed chore to today, tomorrow or a date within 14 days. */
export function ChoreRescheduleSheet({ occurrence, onClose }: { occurrence: ChoreOccurrence | null; onClose: () => void }) {
  const today = useToday();
  const toast = useToast();
  const reschedule = useRescheduleOccurrence();
  const pickerRef = useRef<HTMLInputElement>(null);

  const move = (dueDate: string) => {
    if (!occurrence) return;
    reschedule.mutate(
      { id: occurrence.id, dueDate },
      {
        onSuccess: () => {
          toast.show({ message: `Moved to ${formatRelativeDate(dueDate, today).toLowerCase()}`, tone: 'success' });
          onClose();
        },
        onError: (e) => toast.show({ message: errorMessage(e), tone: 'error' }),
      },
    );
  };

  return (
    <Sheet open={Boolean(occurrence)} onOpenChange={(o) => !o && onClose()} title="Reschedule chore" description={occurrence ? `When should “${occurrence.title}” happen?` : undefined}>
      <div className={styles.optionList}>
        <button type="button" className={styles.option} disabled={reschedule.isPending} onClick={() => move(today)}>
          <span className={styles.metaIcon}>
            <Sun size={20} strokeWidth={1.75} aria-hidden /> Today
          </span>
        </button>
        <button type="button" className={styles.option} disabled={reschedule.isPending} onClick={() => move(addDays(today, 1))}>
          <span className={styles.metaIcon}>
            <Sunrise size={20} strokeWidth={1.75} aria-hidden /> Tomorrow
          </span>
        </button>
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
        <input ref={pickerRef} type="date" className="visually-hidden" tabIndex={-1} aria-hidden min={today} max={addDays(today, 14)} onChange={(e) => e.target.value && move(e.target.value)} />
      </div>
    </Sheet>
  );
}
