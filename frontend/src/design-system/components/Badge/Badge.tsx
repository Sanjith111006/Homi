import type { LucideIcon } from 'lucide-react';
import type { ReactNode } from 'react';
import styles from './Badge.module.css';

export type Tone = 'success' | 'attention' | 'danger' | 'info' | 'neutral';

export interface BadgeProps {
  tone: Tone;
  /** Status colour is always paired with an icon and a label (DESIGN §3.3, §13.1). */
  icon?: LucideIcon;
  children: ReactNode;
}

/** Non-interactive status pill (DESIGN §7.8). */
export function Badge({ tone, icon: Icon, children }: BadgeProps) {
  return (
    <span className={`${styles.badge} ${styles[tone]}`}>
      {Icon ? <Icon size={16} strokeWidth={1.75} aria-hidden /> : null}
      {children}
    </span>
  );
}

const SEVERITY: Record<Tone, number> = { danger: 4, attention: 3, success: 2, info: 1, neutral: 0 };

/** Keeps the two most severe badges (Danger > Attention > Success > Info) (DESIGN §7.8). */
export function mostSevere<T extends { tone: Tone }>(items: T[], max = 2): T[] {
  return [...items].sort((a, b) => SEVERITY[b.tone] - SEVERITY[a.tone]).slice(0, max);
}

/** Status text with icon, for metadata lines ("Expires in 2 days"). */
export function StatusText({ tone, icon: Icon, children }: BadgeProps) {
  const cls = tone === 'neutral' ? 't-muted' : `t-${tone}`;
  return (
    <span className={`${styles.inline} ${cls}`}>
      {Icon ? <Icon size={16} strokeWidth={1.75} aria-hidden /> : null}
      {children}
    </span>
  );
}
