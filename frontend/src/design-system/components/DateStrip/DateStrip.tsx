import { useEffect, useRef, type KeyboardEvent } from 'react';
import { CalendarDays } from 'lucide-react';
import { IconButton } from '../IconButton';
import { Button } from '../Button';
import styles from './DateStrip.module.css';

export interface DateStripProps {
  /** `YYYY-MM-DD` */
  selected: string;
  today: string;
  onSelect: (date: string) => void;
  /** Dates with overdue items get a danger dot (DESIGN §7.21). */
  overdueDates?: string[];
}

function addDays(iso: string, n: number): string {
  const [y, m, d] = iso.split('-').map(Number);
  const date = new Date(Date.UTC(y, m - 1, d + n, 12));
  return date.toISOString().slice(0, 10);
}
const WEEKDAYS = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];
const MONTHS = ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December'];

/** 7 days centred on the selected day, a "Today" shortcut and a full picker (DESIGN §7.21). */
export function DateStrip({ selected, today, onSelect, overdueDates = [] }: DateStripProps) {
  const pickerRef = useRef<HTMLInputElement>(null);
  const stripRef = useRef<HTMLDivElement>(null);
  const keyboardMove = useRef(false);
  const days = Array.from({ length: 7 }, (_, i) => addDays(selected, i - 3));

  // Listbox keyboard pattern (DESIGN §13.2): one Tab stop; arrows move the day, Home/End jump to the ends.
  const onKeyDown = (e: KeyboardEvent<HTMLButtonElement>, iso: string) => {
    const delta = e.key === 'ArrowRight' ? 1 : e.key === 'ArrowLeft' ? -1 : e.key === 'Home' ? -3 : e.key === 'End' ? 3 : 0;
    if (!delta) return;
    e.preventDefault();
    keyboardMove.current = true;
    onSelect(addDays(iso, delta));
  };
  useEffect(() => {
    if (!keyboardMove.current) return;
    keyboardMove.current = false;
    stripRef.current?.querySelector<HTMLButtonElement>('[aria-selected="true"]')?.focus();
  }, [selected]);
  return (
    <div>
      <div className={styles.wrap}>
        <div ref={stripRef} className={styles.strip} role="listbox" aria-label="Choose a day" aria-orientation="horizontal">
          {days.map((iso) => {
            const date = new Date(`${iso}T12:00:00Z`);
            const isSelected = iso === selected;
            const isToday = iso === today;
            const overdue = overdueDates.includes(iso);
            // The name starts with the visible "Tue 8" (WCAG 2.5.3 label in name, for voice control);
            // the rest is read by screen readers only.
            const rest = `${MONTHS[date.getUTCMonth()]}${isToday ? ', today' : ''}${overdue ? ', has overdue items' : ''}`;
            return (
              <button
                key={iso}
                type="button"
                role="option"
                aria-selected={isSelected}
                tabIndex={isSelected ? 0 : -1}
                className={[styles.day, isSelected ? styles.selected : '', isToday ? styles.today : ''].join(' ')}
                onClick={() => onSelect(iso)}
                onKeyDown={(e) => onKeyDown(e, iso)}
              >
                <span className={styles.weekday}>{WEEKDAYS[date.getUTCDay()]}</span>{' '}
                <span className={styles.num}>{date.getUTCDate()}</span>{' '}
                <span className="visually-hidden">{rest}</span>
                {isToday ? <span className={styles.dot} aria-hidden /> : null}
                {overdue ? <span className={styles.dangerDot} aria-hidden /> : null}
              </button>
            );
          })}
        </div>
        <div className={styles.picker}>
          <IconButton
            icon={CalendarDays}
            label="Pick a date"
            onClick={() => {
              const el = pickerRef.current;
              if (!el) return;
              if (typeof el.showPicker === 'function') el.showPicker();
              else el.focus();
            }}
          />
          <input
            ref={pickerRef}
            type="date"
            tabIndex={-1}
            aria-hidden
            className={styles.hiddenInput}
            value={selected}
            onChange={(e) => e.target.value && onSelect(e.target.value)}
          />
        </div>
      </div>
      {selected !== today ? (
        <div className={styles.toolbar}>
          <Button variant="ghost" size="sm" onClick={() => onSelect(today)}>
            Today
          </Button>
        </div>
      ) : null}
    </div>
  );
}
