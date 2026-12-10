import type { LocalDate, LocalTime, Weekday } from '@/api/contract';

/**
 * Date helpers on plain `YYYY-MM-DD` strings (API.md §2.2). Dates are handled as calendar days
 * at UTC noon internally, so daylight-saving changes never shift a day. No date library (AGENTS §5).
 */
export const DEFAULT_TIMEZONE = 'Asia/Kolkata'; // PRD A1

const MONTHS = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];
const WEEKDAYS_SHORT = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];
export const WEEKDAY_CODES: Weekday[] = ['MON', 'TUE', 'WED', 'THU', 'FRI', 'SAT', 'SUN'];
export const WEEKDAY_LABELS: Record<Weekday, string> = {
  MON: 'Mon',
  TUE: 'Tue',
  WED: 'Wed',
  THU: 'Thu',
  FRI: 'Fri',
  SAT: 'Sat',
  SUN: 'Sun',
};

function toDate(iso: LocalDate): Date {
  const [y, m, d] = iso.split('-').map(Number);
  return new Date(Date.UTC(y, m - 1, d, 12));
}

function fromDate(date: Date): LocalDate {
  return date.toISOString().slice(0, 10);
}

/** Today's date in the given IANA time zone. */
export function todayISO(timeZone: string = DEFAULT_TIMEZONE, now: Date = new Date()): LocalDate {
  const parts = new Intl.DateTimeFormat('en-CA', { timeZone, year: 'numeric', month: '2-digit', day: '2-digit' }).format(now);
  return parts;
}

/** Current local time `HH:mm` in the given zone. */
export function nowTime(timeZone: string = DEFAULT_TIMEZONE, now: Date = new Date()): LocalTime {
  return new Intl.DateTimeFormat('en-GB', { timeZone, hour: '2-digit', minute: '2-digit', hour12: false }).format(now);
}

export function addDays(iso: LocalDate, days: number): LocalDate {
  const d = toDate(iso);
  d.setUTCDate(d.getUTCDate() + days);
  return fromDate(d);
}

export function daysBetween(from: LocalDate, to: LocalDate): number {
  return Math.round((toDate(to).getTime() - toDate(from).getTime()) / 86_400_000);
}

export function weekdayShort(iso: LocalDate): string {
  return WEEKDAYS_SHORT[toDate(iso).getUTCDay()];
}

export function weekdayCode(iso: LocalDate): Weekday {
  const idx = toDate(iso).getUTCDay(); // 0 = Sunday
  return WEEKDAY_CODES[(idx + 6) % 7];
}

export function dayOfMonth(iso: LocalDate): number {
  return toDate(iso).getUTCDate();
}

/** "14 Dec" */
export function formatShortDate(iso: LocalDate): string {
  const d = toDate(iso);
  return `${d.getUTCDate()} ${MONTHS[d.getUTCMonth()]}`;
}

/** "14 Dec 2026" (DESIGN §14.4 full date) */
export function formatFullDate(iso: LocalDate): string {
  const d = toDate(iso);
  return `${d.getUTCDate()} ${MONTHS[d.getUTCMonth()]} ${d.getUTCFullYear()}`;
}

/** "Thursday, 10 December" for page subtitles. */
export function formatLongDate(iso: LocalDate): string {
  const d = toDate(iso);
  const weekday = new Intl.DateTimeFormat('en-IN', { weekday: 'long', timeZone: 'UTC' }).format(d);
  const month = new Intl.DateTimeFormat('en-IN', { month: 'long', timeZone: 'UTC' }).format(d);
  return `${weekday}, ${d.getUTCDate()} ${month}`;
}

/** Today, Tomorrow, Yesterday, weekday within 6 days, then "14 Dec" (DESIGN §14.4). */
export function formatRelativeDate(iso: LocalDate, today: LocalDate): string {
  const diff = daysBetween(today, iso);
  if (diff === 0) return 'Today';
  if (diff === 1) return 'Tomorrow';
  if (diff === -1) return 'Yesterday';
  if (diff > 1 && diff <= 6) return weekdayShort(iso);
  return formatShortDate(iso);
}

/** Minutes since midnight for `HH:mm`. */
export function timeToMinutes(time: LocalTime): number {
  const [h, m] = time.split(':').map(Number);
  return h * 60 + m;
}

export function minutesToTime(minutes: number): LocalTime {
  const h = Math.floor(minutes / 60) % 24;
  const m = minutes % 60;
  return `${String(h).padStart(2, '0')}:${String(m).padStart(2, '0')}`;
}

/** Monday of the week containing `iso`. */
export function startOfWeek(iso: LocalDate): LocalDate {
  const idx = (toDate(iso).getUTCDay() + 6) % 7;
  return addDays(iso, -idx);
}

/** Date of the coming Saturday (or today if Saturday) for the "This weekend" quick pick. */
export function nextWeekend(today: LocalDate): LocalDate {
  const idx = toDate(today).getUTCDay();
  const toSat = (6 - idx + 7) % 7;
  return addDays(today, toSat);
}

/** Greeting by hour, for the dashboard header. */
export function greetingFor(time: LocalTime): string {
  const h = Number(time.slice(0, 2));
  if (h < 12) return 'Good morning';
  if (h < 17) return 'Good afternoon';
  return 'Good evening';
}
