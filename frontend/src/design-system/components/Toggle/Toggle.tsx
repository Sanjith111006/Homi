import { useId, type ReactNode } from 'react';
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
}

/** 44 × 24 switch, label left, switch right (DESIGN §7.5). */
export function Toggle({ checked, onChange, label, description, disabled, bare, ariaLabel }: ToggleProps) {
  const id = useId();
  const sw = (
    <button
      type="button"
      role="switch"
      aria-checked={checked}
      aria-labelledby={bare ? undefined : `${id}-label`}
      aria-describedby={description && !bare ? `${id}-desc` : undefined}
      aria-label={bare ? ariaLabel ?? (typeof label === 'string' ? label : undefined) : undefined}
      disabled={disabled}
      className={styles.switch}
      onClick={() => onChange(!checked)}
    >
      <span className={styles.thumb} />
    </button>
  );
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
