import { useId, type ReactNode } from 'react';
import { Tooltip } from '../Tooltip';
import { useWriteBlocked } from '../WriteGuard';
import styles from './Toggle.module.css';

export interface ToggleProps {
  checked: boolean;
  onChange: (checked: boolean) => void;
  label: ReactNode;
  description?: ReactNode;
  disabled?: boolean;
  /** Render only the switch; `label` is then used as the accessible name. */
  bare?: boolean;
  ariaLabel?: string;
  /** Switches save at once, so they are off while offline. Set false for one that only changes the view or a form. */
  write?: boolean;
}

/** 44 × 24 switch, label left, switch right (DESIGN §7.5). */
export function Toggle({ checked, onChange, label, description, disabled, bare, ariaLabel, write = true }: ToggleProps) {
  const id = useId();
  const reason = useWriteBlocked();
  const blocked = write && reason !== null;
  const control = (
    <button
      type="button"
      role="switch"
      aria-checked={checked}
      aria-labelledby={bare ? undefined : `${id}-label`}
      aria-describedby={description && !bare ? `${id}-desc` : undefined}
      aria-label={bare ? ariaLabel ?? (typeof label === 'string' ? label : undefined) : undefined}
      disabled={disabled}
      aria-disabled={blocked || undefined}
      className={styles.switch}
      onClick={() => !blocked && onChange(!checked)}
    >
      <span className={styles.thumb} />
    </button>
  );
  const sw = blocked ? <Tooltip content={reason}>{control}</Tooltip> : control;
  if (bare) return sw;
  return (
    <div className={styles.row}>
      <div className={styles.text}>
        <span id={`${id}-label`}>{label}</span>
        {description ? (
          <span id={`${id}-desc`} className={styles.description}>
            {description}
          </span>
        ) : null}
      </div>
      {sw}
    </div>
  );
}
