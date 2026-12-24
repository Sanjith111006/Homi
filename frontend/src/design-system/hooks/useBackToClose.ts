import { useEffect, useRef } from 'react';

let counter = 0;
/** history.back() is asynchronous: a sheet opened meanwhile waits, so the late "back" doesn't close it. */
let goingBack: Promise<void> | null = null;

function goBack() {
  goingBack = new Promise((resolve) => {
    const finish = () => {
      window.removeEventListener('popstate', finish);
      clearTimeout(fallback);
      goingBack = null;
      resolve();
    };
    const fallback = setTimeout(finish, 500);
    window.addEventListener('popstate', finish);
    window.history.back();
  });
}

/**
 * Browser Back closes the open sheet before it changes the page (DESIGN §8.6). While open, one history entry with
 * the same URL stands for the sheet. `onBack` returns false when the sheet stays open (unsaved changes).
 */
export function useBackToClose(open: boolean, onBack: () => boolean): void {
  const onBackRef = useRef(onBack);
  onBackRef.current = onBack;

  useEffect(() => {
    if (!open) return;
    counter += 1;
    const id = counter;
    let active = true;
    let pushed = false;
    const push = () => {
      window.history.pushState({ ...window.history.state, homiOverlay: id }, '');
      pushed = true;
    };
    const isOurs = () => (window.history.state as { homiOverlay?: number } | null)?.homiOverlay === id;
    const onPop = () => {
      if (!pushed || isOurs()) return;
      pushed = false;
      if (!onBackRef.current()) push();
    };
    const start = () => {
      if (!active) return;
      push();
      window.addEventListener('popstate', onPop);
    };
    if (goingBack) void goingBack.then(start);
    else start();
    return () => {
      active = false;
      window.removeEventListener('popstate', onPop);
      // Closed with a button: drop the extra entry. After Back or a page change it is no longer the current one.
      if (pushed && isOurs()) goBack();
    };
  }, [open]);
}
