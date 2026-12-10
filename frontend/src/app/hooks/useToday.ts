import { useEffect, useState } from 'react';
import { DEFAULT_TIMEZONE, todayISO } from '@/lib/format/dates';
import { useAuth } from '../providers/AuthProvider';

/** The household's timezone (PRD A1); Asia/Kolkata before a household exists. */
export function useTimezone(): string {
  const { me } = useAuth();
  return me?.household?.timezone ?? DEFAULT_TIMEZONE;
}

/** Today's date in the household timezone, updating at midnight while the app is open. */
export function useToday(): string {
  const tz = useTimezone();
  const [today, setToday] = useState(() => todayISO(tz));
  useEffect(() => {
    setToday(todayISO(tz));
    const id = setInterval(() => setToday(todayISO(tz)), 60_000);
    return () => clearInterval(id);
  }, [tz]);
  return today;
}
