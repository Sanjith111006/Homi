import type { Instant, LocalDate, LocalTime } from '@/api/contract';
import { daysBetween, formatRelativeDate, formatShortDate, timeToMinutes, todayISO, DEFAULT_TIMEZONE } from './dates';

/** "8:00 PM" — 12-hour with AM/PM (DESIGN §14.4, DD4 recommendation A). */
export function formatTime(time: LocalTime | null | undefined): string {
  if (!time) return '';
  const [hStr, mStr] = time.split(':');
  const h = Number(hStr);
  const suffix = h >= 12 ? 'PM' : 'AM';
  const h12 = h % 12 === 0 ? 12 : h % 12;
  return `${h12}:${mStr} ${suffix}`;
}

/** "Tomorrow, 8:00 PM", "Sat, 8:00 PM", "14 Dec". */
export function formatWhen(date: LocalDate | null, time: LocalTime | null, today: LocalDate): string {
  if (!date) return time ? formatTime(time) : '';
  const day = formatRelativeDate(date, today);
  if (!time) return day;
  return day === 'Today' ? formatTime(time) : `${day}, ${formatTime(time)}`;
}

/** "25 min", "1 h 15 min", "2 h" */
export function formatDuration(minutes: number): string {
  const m = Math.max(0, Math.round(minutes));
  if (m < 60) return `${m} min`;
  const h = Math.floor(m / 60);
  const rest = m % 60;
  return rest ? `${h} h ${rest} min` : `${h} h`;
}

export type DueState = { kind: 'overdue' | 'soon' | 'later' | 'none'; label: string };

/**
 * Relative due label within 24 h (DESIGN §14.4): "Due in 40 min", "Overdue by 2 h".
 * "soon" = within 60 min (DESIGN §3.4 Attention).
 */
export function dueState(
  date: LocalDate | null,
  time: LocalTime | null,
  isOverdue: boolean,
  now: Date = new Date(),
  timeZone: string = DEFAULT_TIMEZONE,
): DueState {
  const today = todayISO(timeZone, now);
  const nowMin = timeToMinutes(
    new Intl.DateTimeFormat('en-GB', { timeZone, hour: '2-digit', minute: '2-digit', hour12: false }).format(now),
  );
  if (!date) return { kind: 'none', label: '' };
  const dayDiff = daysBetween(today, date);
  const dueMin = time ? timeToMinutes(time) : 24 * 60;
  const minutesUntil = dayDiff * 24 * 60 + (dueMin - nowMin);
  if (isOverdue || minutesUntil < 0) {
    const late = Math.abs(minutesUntil);
    if (!time || late >= 24 * 60) return { kind: 'overdue', label: 'Overdue' };
    return { kind: 'overdue', label: `Overdue by ${formatDuration(late < 60 ? late : Math.floor(late / 60) * 60)}` };
  }
  if (time && minutesUntil <= 60) return { kind: 'soon', label: `Due in ${formatDuration(minutesUntil)}` };
  return { kind: 'later', label: '' };
}

/** Notification timestamps: "Just now", "5 min ago", "3 h ago", "Yesterday", "14 Dec". */
export function formatRelativeInstant(instant: Instant, now: Date = new Date(), timeZone: string = DEFAULT_TIMEZONE): string {
  const then = new Date(instant);
  const diffMin = Math.round((now.getTime() - then.getTime()) / 60000);
  if (diffMin < 1) return 'Just now';
  if (diffMin < 60) return `${diffMin} min ago`;
  const today = todayISO(timeZone, now);
  const day = todayISO(timeZone, then);
  if (day === today) return `${Math.floor(diffMin / 60)} h ago`;
  if (daysBetween(day, today) === 1) return 'Yesterday';
  return formatShortDate(day);
}

/** "8:00 PM" for an instant, in the household zone. */
export function formatInstantTime(instant: Instant, timeZone: string = DEFAULT_TIMEZONE): string {
  const t = new Intl.DateTimeFormat('en-GB', { timeZone, hour: '2-digit', minute: '2-digit', hour12: false }).format(new Date(instant));
  return formatTime(t);
}
