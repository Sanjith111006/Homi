import styles from './Spinner.module.css';

export interface SpinnerProps {
  size?: 16 | 20;
  /** Inherit the text colour (inside buttons) or use primary. */
  tone?: 'inherit' | 'primary';
  label?: string;
}

/** Inline spinner, used only inside buttons and small areas (DESIGN §7.23). */
export function Spinner({ size = 20, tone = 'inherit', label }: SpinnerProps) {
  return (
    <span
      className={[styles.spinner, size === 16 ? styles.s16 : styles.s20, tone === 'primary' ? styles.primary : ''].join(' ')}
      role={label ? 'status' : undefined}
      aria-label={label}
      aria-hidden={label ? undefined : true}
    />
  );
}
