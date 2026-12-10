import type { CSSProperties } from 'react';
import { useDelayedFlag } from '../../hooks/useDelayedFlag';
import styles from './Skeleton.module.css';

export function SkeletonBlock({ width = '100%', height = 16, radius, style }: { width?: string | number; height?: number; radius?: string; style?: CSSProperties }) {
  return <span className={styles.block} style={{ width, height, borderRadius: radius, ...style }} aria-hidden />;
}

/** Skeleton rows matching list rows: title at 60%, metadata at 40% (DESIGN §7.23). */
export function SkeletonRows({ count = 5, leading = true }: { count?: number; leading?: boolean }) {
  return (
    <div className={styles.list} aria-hidden>
      {Array.from({ length: count }, (_, i) => (
        <div key={i} className={styles.row}>
          {leading ? <SkeletonBlock width={24} height={24} /> : null}
          <div className={styles.lines}>
            <SkeletonBlock width="60%" height={16} />
            <SkeletonBlock width="40%" height={12} />
          </div>
        </div>
      ))}
    </div>
  );
}

export function SkeletonCards({ count = 4, imageRatio = '4 / 3' }: { count?: number; imageRatio?: string }) {
  return (
    <div className={styles.cards} aria-hidden>
      {Array.from({ length: count }, (_, i) => (
        <div key={i} className={styles.card}>
          <SkeletonBlock height={0} radius="0" style={{ aspectRatio: imageRatio, height: 'auto' }} />
          <div className={styles.cardBody}>
            <SkeletonBlock width="70%" height={18} />
            <SkeletonBlock width="45%" height={12} />
            <SkeletonBlock width="100%" height={6} />
          </div>
        </div>
      ))}
    </div>
  );
}

/** Wraps skeletons; adds "Still loading…" after 3 s, announced politely (DESIGN §10.1). */
export function LoadingState({ children, label = 'Loading' }: { children: React.ReactNode; label?: string }) {
  const slow = useDelayedFlag(true, 3000);
  return (
    <div aria-busy="true">
      <span className="visually-hidden" role="status">
        {label}
      </span>
      <p className={styles.slow} aria-live="polite">
        {slow ? 'Still loading…' : ''}
      </p>
      {children}
    </div>
  );
}
