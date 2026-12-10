import { useCallback, useEffect, useRef } from 'react';

/**
 * Collects stepper taps and sends one delta after `delayMs` of quiet (DESIGN §11.3, ARCHITECTURE §5.3).
 * The value on screen changes instantly; the server only ever receives "change by N".
 */
export function useDebouncedDelta(send: (delta: number) => void, delayMs = 600) {
  const pending = useRef(0);
  const timer = useRef<ReturnType<typeof setTimeout> | null>(null);
  const sendRef = useRef(send);
  sendRef.current = send;

  const flush = useCallback(() => {
    if (timer.current) clearTimeout(timer.current);
    timer.current = null;
    const delta = Math.round(pending.current * 1000) / 1000;
    pending.current = 0;
    if (delta !== 0) sendRef.current(delta);
  }, []);

  const push = useCallback(
    (delta: number) => {
      pending.current += delta;
      if (timer.current) clearTimeout(timer.current);
      timer.current = setTimeout(flush, delayMs);
    },
    [delayMs, flush],
  );

  useEffect(() => flush, [flush]);
  return push;
}
