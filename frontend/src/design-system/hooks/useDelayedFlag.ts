import { useEffect, useState } from 'react';

/** Becomes true after `active` has stayed true for `delayMs`. Drives "Still loading…" (DESIGN §10.1). */
export function useDelayedFlag(active: boolean, delayMs: number): boolean {
  const [flag, setFlag] = useState(false);
  useEffect(() => {
    if (!active) {
      setFlag(false);
      return;
    }
    const id = setTimeout(() => setFlag(true), delayMs);
    return () => clearTimeout(id);
  }, [active, delayMs]);
  return flag;
}
