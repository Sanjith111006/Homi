import type { ReactNode } from 'react';
import { CircleAlert, Lock, RotateCw, type LucideIcon } from 'lucide-react';
import { Button } from '../Button';
import styles from './EmptyState.module.css';

export interface EmptyStateProps {
  icon?: LucideIcon;
  /** One-line headline from PRD §13.2. */
  title: string;
  description?: ReactNode;
  /** One primary or secondary button for the next step. */
  action?: ReactNode;
  headingLevel?: 2 | 3;
}

/** Icon circle · headline · one sentence · one action (DESIGN §10.2). No emoji. */
export function EmptyState({ icon: Icon, title, description, action, headingLevel = 2 }: EmptyStateProps) {
  const H = headingLevel === 2 ? 'h2' : 'h3';
  return (
    <div className={styles.empty}>
      {Icon ? (
        <span className={styles.circle} aria-hidden>
          <Icon size={24} strokeWidth={1.75} />
        </span>
      ) : null}
      <H className={styles.title}>{title}</H>
      {description ? <p className={styles.description}>{description}</p> : null}
      {action ? <div className={styles.actions}>{action}</div> : null}
    </div>
  );
}

/** No results for the current filters: no icon circle, secondary "Clear filters" (DESIGN §10.2). */
export function FilteredEmpty({ title, onClear, action }: { title: string; onClear?: () => void; action?: ReactNode }) {
  return (
    <EmptyState
      title={title}
      action={
        action ??
        (onClear ? (
          <Button variant="secondary" onClick={onClear}>
            Clear filters
          </Button>
        ) : undefined)
      }
    />
  );
}

export interface ErrorStateProps {
  title: string;
  reason?: string;
  onRetry?: () => void;
  kind?: 'error' | 'forbidden' | 'notFound';
  action?: ReactNode;
}

/** Whole-page failure, 403 and 404 states (DESIGN §10.3). */
export function ErrorState({ title, reason, onRetry, kind = 'error', action }: ErrorStateProps) {
  const Icon = kind === 'forbidden' ? Lock : CircleAlert;
  return (
    <div className={styles.empty} role={kind === 'error' ? 'alert' : undefined}>
      <span className={`${styles.circle} ${kind === 'error' ? styles.dangerCircle : ''}`} aria-hidden>
        <Icon size={24} strokeWidth={1.75} />
      </span>
      <h2 className={styles.title}>{title}</h2>
      {reason ? <p className={styles.description}>{reason}</p> : null}
      <div className={styles.actions}>
        {onRetry ? (
          <Button variant="secondary" icon={RotateCw} onClick={onRetry}>
            Try again
          </Button>
        ) : null}
        {action}
      </div>
    </div>
  );
}

/** Compact error for one dashboard card; other cards keep working (DESIGN §10.3). */
export function InlineError({ message, onRetry }: { message: string; onRetry?: () => void }) {
  return (
    <div className={styles.compact} role="alert">
      <CircleAlert size={20} strokeWidth={1.75} aria-hidden />
      <span>{message}</span>
      {onRetry ? (
        <Button variant="ghost" size="sm" onClick={onRetry}>
          Try again
        </Button>
      ) : null}
    </div>
  );
}

export const emptyStateStyles = styles;
