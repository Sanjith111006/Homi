import { useEffect, useState } from 'react';

/** Enough height lost to be an on-screen keyboard, not a collapsing browser bar. */
const KEYBOARD_MIN_PX = 150;

function isTyping(): boolean {
  const el = document.activeElement;
  return el instanceof HTMLElement && (el.isContentEditable || el.matches('input, textarea, select'));
}

/** True while the on-screen keyboard is open, so the tab bar can hide (DESIGN §8.2). */
export function useKeyboardOpen(): boolean {
  const [open, setOpen] = useState(false);
  useEffect(() => {
    const viewport = window.visualViewport;
    if (!viewport) return;
    // Android may shrink the layout viewport too, so compare with the tallest size seen at this width.
    let width = window.innerWidth;
    let tallest = Math.max(window.innerHeight, viewport.height);
    const update = () => {
      if (window.innerWidth !== width) {
        width = window.innerWidth;
        tallest = window.innerHeight;
      }
      tallest = Math.max(tallest, window.innerHeight);
      setOpen(isTyping() && viewport.scale <= 1.01 && tallest - viewport.height > KEYBOARD_MIN_PX);
    };
    viewport.addEventListener('resize', update);
    document.addEventListener('focusout', update);
    return () => {
      viewport.removeEventListener('resize', update);
      document.removeEventListener('focusout', update);
    };
  }, []);
  return open;
}
