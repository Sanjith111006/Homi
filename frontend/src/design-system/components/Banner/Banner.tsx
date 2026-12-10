import type { ReactNode } from 'react';
import { CircleAlert, Info, X, type LucideIcon } from 'lucide-react';
import { IconButton } from '../IconButton';
import styles from './Banner.module.css';

export interface BannerProps {
  tone?: 'info' | 'attention' | 'danger';
  icon?: LucideIcon;
  children: ReactNode;
  onDismiss?: () => void;
  fullBleed?: boolean;
}

/** Persistent full-width notice below the page header: offline, push blocked, simulated devices (DESIGN §7.19). */
export function Banner({ tone = 'info', icon, children, onDismiss, fullBleed }: BannerProps) {
  const Icon = icon ?? (tone === 'info' ? Info : CircleAlert);
  return (
    <div className={[styles.banner, styles[tone], fullBleed ? styles.fullBleed : ''].join(' ')} role="status">
      <Icon size={20} strokeWidth={1.75} aria-hidden />
      <p className={styles.text}>{children}</p>
      {onDismiss ? <IconButton className={styles.close} icon={X} label="Dismiss" onClick={onDismiss} showTooltip={false} /> : null}
    </div>
  );
}
