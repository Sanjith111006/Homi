import { describe, expect, it } from 'vitest';
import { addDays, daysBetween, formatRelativeDate, formatShortDate, startOfWeek } from './dates';
import { formatQuantity } from './quantity';
import { formatTime, formatWhen } from './time';

describe('formatTime (12-hour, DD4)', () => {
  it.each([
    ['00:05', '12:05 AM'],
    ['09:30', '9:30 AM'],
    ['12:00', '12:00 PM'],
    ['20:00', '8:00 PM'],
  ])('%s → %s', (input, out) => expect(formatTime(input)).toBe(out));

  it('returns an empty string for no time', () => {
    expect(formatTime(null)).toBe('');
  });
});

describe('dates', () => {
  it('adds days across month and year ends', () => {
    expect(addDays('2026-12-31', 1)).toBe('2027-01-01');
    expect(addDays('2026-03-01', -1)).toBe('2026-02-28');
    expect(daysBetween('2026-12-10', '2026-12-14')).toBe(4);
  });

  it('formats relative dates the way DESIGN §14.4 asks', () => {
    const today = '2026-12-10';
    expect(formatRelativeDate(today, today)).toBe('Today');
    expect(formatRelativeDate('2026-12-11', today)).toBe('Tomorrow');
    expect(formatRelativeDate('2026-12-09', today)).toBe('Yesterday');
    expect(formatRelativeDate('2026-12-25', today)).toBe(formatShortDate('2026-12-25'));
    expect(formatShortDate('2026-12-25')).toBe('25 Dec');
  });

  it('starts weeks on Monday', () => {
    expect(startOfWeek('2026-12-10')).toBe('2026-12-07');
    expect(startOfWeek('2026-12-13')).toBe('2026-12-07');
  });

  it('omits the day for today in formatWhen', () => {
    expect(formatWhen('2026-12-10', '20:00', '2026-12-10')).toBe('8:00 PM');
    expect(formatWhen('2026-12-11', '20:00', '2026-12-10')).toBe('Tomorrow, 8:00 PM');
  });
});

describe('formatQuantity', () => {
  it('pairs amounts with unit labels', () => {
    expect(formatQuantity(200, 'G')).toBe('200 g');
    expect(formatQuantity(1.5, 'L')).toMatch(/^1\.5 /);
  });
});

describe('member names (API.md §7.1 former members)', () => {
  it('falls back when a user has left', async () => {
    const { refFirstName, refName } = await import('./labels');
    expect(refFirstName({ id: 'u1', name: 'Asha Rao', colourIndex: 1, formerMember: false })).toBe('Asha');
    expect(refFirstName({ id: null, name: null, colourIndex: null, formerMember: true })).toBe('a former member');
    expect(refName(null)).toBe('Former member');
  });
});
