import { useEffect, useRef, useState } from 'react';
import { RotateCw } from 'lucide-react';
import { Spinner, useIsDesktop } from '@/design-system';
import { useRefreshPage } from '@/lib/hooks/useRefreshPage';
import styles from './PullToRefresh.module.css';

/** Finger distance that starts a refresh; the indicator follows at half that. */
const TRIGGER_PX = 120;

/** Pull down at the top of a page to reload it (DESIGN §11.3). Touch only; the overflow menu has the button. */
export function PullToRefresh() {
  const isDesktop = useIsDesktop();
  const { refresh, refreshing } = useRefreshPage();
  const [pull, setPull] = useState(0);
  const busy = useRef(false);
  busy.current = refreshing;

  useEffect(() => {
    if (isDesktop) return;
    let start: { x: number; y: number } | null = null;
    let distance = 0;
    const reset = () => {
      start = null;
      distance = 0;
      setPull(0);
    };
    const onStart = (e: TouchEvent) => {
      const inOverlay = e.target instanceof Element && e.target.closest('[role="dialog"], [role="alertdialog"], [role="menu"]');
      start = window.scrollY <= 0 && e.touches.length === 1 && !busy.current && !inOverlay ? { x: e.touches[0].clientX, y: e.touches[0].clientY } : null;
      distance = 0;
    };
    const onMove = (e: TouchEvent) => {
      if (!start) return;
      const dy = e.touches[0].clientY - start.y;
      const dx = Math.abs(e.touches[0].clientX - start.x);
      // A sideways swipe scrolls chips or the date strip; scrolling down is just scrolling.
      if (e.touches.length > 1 || window.scrollY > 0 || (distance === 0 && dx > Math.abs(dy))) return reset();
      distance = Math.max(0, dy);
      setPull(Math.min(distance, TRIGGER_PX * 1.25));
    };
    const onEnd = () => {
      if (start && distance >= TRIGGER_PX) void refresh();
      reset();
    };
    window.addEventListener('touchstart', onStart, { passive: true });
    window.addEventListener('touchmove', onMove, { passive: true });
    window.addEventListener('touchend', onEnd);
    window.addEventListener('touchcancel', reset);
    return () => {
      window.removeEventListener('touchstart', onStart);
      window.removeEventListener('touchmove', onMove);
      window.removeEventListener('touchend', onEnd);
      window.removeEventListener('touchcancel', reset);
    };
  }, [isDesktop, refresh]);

  const visible = refreshing || pull > 8;
  return (
    <div className={styles.region} role="status" aria-live="polite">
      {visible ? (
        <span className={styles.indicator} style={{ transform: `translateY(${refreshing ? TRIGGER_PX / 2 : pull / 2}px)` }}>
          {refreshing ? <Spinner size={20} /> : <RotateCw size={20} strokeWidth={1.75} style={{ transform: `rotate(${(pull / TRIGGER_PX) * 270}deg)` }} aria-hidden />}
          {refreshing ? <span className="visually-hidden">Refreshing</span> : null}
        </span>
      ) : null}
    </div>
  );
}
