import { useCallback, useEffect, useRef, useState } from 'react';

/**
 * Keeps a ticked row in its group for 1 s before it moves to Completed (DESIGN §11.3).
 * `hold(id, group)` pins it; `groupOf(id)` is that group until the time is up.
 */
export function useLinger<G extends string>(ms = 1000) {
  const [held, setHeld] = useState<Readonly<Record<string, G>>>({});
  const timers = useRef(new Map<string, ReturnType<typeof setTimeout>>());

  const release = useCallback((id: string) => {
    clearTimeout(timers.current.get(id));
    timers.current.delete(id);
    setHeld((h) => Object.fromEntries(Object.entries(h).filter(([k]) => k !== id)) as Record<string, G>);
  }, []);

  const hold = useCallback(
    (id: string, group: G) => {
      clearTimeout(timers.current.get(id));
      setHeld((h) => ({ ...h, [id]: group }));
      timers.current.set(
        id,
        setTimeout(() => release(id), ms),
      );
    },
    [ms, release],
  );

  useEffect(() => {
    const pending = timers.current;
    return () => pending.forEach((t) => clearTimeout(t));
  }, []);

  return { held, hold, release };
}
