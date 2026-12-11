import { useCallback, useLayoutEffect, useRef } from 'react';

/**
 * Radix returns focus only to its own Dialog.Trigger. HOMI opens sheets and dialogs from ordinary buttons
 * (controlled `open`), so remember what had focus when the overlay opened and put focus back there on close
 * (DESIGN §13.2). Pass the returned handler as `onCloseAutoFocus`.
 */
export function useReturnFocus(open: boolean): (event: Event) => void {
  const returnTo = useRef<HTMLElement | null>(null);
  // Layout effects run before Radix's focus scope moves focus into the overlay.
  useLayoutEffect(() => {
    if (open) returnTo.current = document.activeElement instanceof HTMLElement ? document.activeElement : null;
  }, [open]);
  return useCallback((event: Event) => {
    const target = returnTo.current;
    returnTo.current = null;
    if (target && target.isConnected) {
      event.preventDefault();
      target.focus();
    }
  }, []);
}
