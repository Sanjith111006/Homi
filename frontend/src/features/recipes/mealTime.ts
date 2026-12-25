import type { MealType } from '@/api/contract';
import { nowTime, timeToMinutes } from '@/lib/format/dates';

/** The meal people are most likely thinking about at this time of day. */
export function mealTypeForNow(): MealType {
  const m = timeToMinutes(nowTime());
  if (m < 11 * 60) return 'BREAKFAST';
  if (m < 16 * 60) return 'LUNCH';
  if (m < 18 * 60 + 30) return 'SNACK';
  return 'DINNER';
}
