import styles from './ProgressBar.module.css';

/** Linear upload progress (DESIGN §7.23). Omit `value` for an indeterminate bar. */
export function ProgressBar({ value, label }: { value?: number; label: string }) {
  return (
    <div className={styles.track} role="progressbar" aria-label={label} aria-valuemin={0} aria-valuemax={100} aria-valuenow={value}>
      <div className={`${styles.fill} ${value === undefined ? styles.indeterminate : ''}`} style={value !== undefined ? { width: `${value}%` } : undefined} />
    </div>
  );
}
