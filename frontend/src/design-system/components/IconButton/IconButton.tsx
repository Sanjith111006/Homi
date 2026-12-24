import { forwardRef, type ButtonHTMLAttributes } from 'react';
import { Link } from 'react-router-dom';
import type { LucideIcon } from 'lucide-react';
import { Tooltip } from '../Tooltip';
import { useWriteBlocked } from '../WriteGuard';
import styles from './IconButton.module.css';

export interface IconButtonProps extends Omit<ButtonHTMLAttributes<HTMLButtonElement>, 'children'> {
  icon: LucideIcon;
  /** Accessible label, also shown as the desktop tooltip (DESIGN §6.1). */
  label: string;
  tone?: 'ink' | 'primary';
  /** Numeric badge, e.g. unread notifications. */
  badge?: number;
  showTooltip?: boolean;
  /** Saves something, so it is off while offline (DESIGN §10.3). */
  write?: boolean;
}

/** 44 × 44 icon-only button (DESIGN §7.2). */
export const IconButton = forwardRef<HTMLButtonElement, IconButtonProps>(function IconButton(
  { icon: Icon, label, tone = 'ink', badge, showTooltip = true, className, type = 'button', write, onClick, ...rest },
  ref,
) {
  const accessibleName = badge ? `${label}, ${badge} unread` : label;
  const reason = useWriteBlocked();
  const blocked = write && reason !== null;
  const button = (
    <button
      ref={ref}
      type={type}
      aria-label={accessibleName}
      className={[styles.iconButton, tone === 'primary' ? styles.primary : '', className ?? ''].join(' ')}
      {...rest}
      aria-disabled={blocked || rest['aria-disabled']}
      onClick={blocked ? (e) => e.preventDefault() : onClick}
    >
      <Icon size={20} strokeWidth={1.75} aria-hidden />
      {badge ? (
        <span className={styles.badge} aria-hidden>
          {badge > 99 ? '99+' : badge}
        </span>
      ) : null}
    </button>
  );
  return showTooltip || blocked ? <Tooltip content={blocked ? reason : label}>{button}</Tooltip> : button;
});

export interface IconLinkProps {
  icon: LucideIcon;
  label: string;
  to: string;
  badge?: number;
}

/** Icon-only router link with the same look (e.g. the notifications bell). */
export function IconLink({ icon: Icon, label, to, badge }: IconLinkProps) {
  const accessibleName = badge ? `${label}, ${badge} unread` : label;
  return (
    <Tooltip content={label}>
      <Link to={to} aria-label={accessibleName} className={styles.iconButton}>
        <Icon size={20} strokeWidth={1.75} aria-hidden />
        {badge ? (
          <span className={styles.badge} aria-hidden>
            {badge > 99 ? '99+' : badge}
          </span>
        ) : null}
      </Link>
    </Tooltip>
  );
}
