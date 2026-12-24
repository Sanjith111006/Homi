import { useEffect, useRef, useState } from 'react';
import { Minus, Plus } from 'lucide-react';
import { useWriteBlocked } from '../WriteGuard';
import styles from './QuantityStepper.module.css';

export interface QuantityStepperProps {
  value: number;
  onChange: (value: number) => void;
  step: number;
  /** Formats the value with its unit, e.g. (2) => "2 packets". */
  format: (value: number) => string;
  /** Item name for accessible labels: "Decrease milk" (DESIGN §13.4). */
  itemName: string;
  min?: number;
  max?: number;
  disabled?: boolean;
  /** Each tap saves (pantry rows), so it is off while offline. */
  write?: boolean;
}

/**
 * Pill stepper for pantry quantity and servings (DESIGN §7.6).
 * Reaching 0 never deletes; tapping the value allows exact entry.
 */
export function QuantityStepper({ value, onChange, step, format, itemName, min = 0, max = Number.POSITIVE_INFINITY, disabled: disabledProp, write }: QuantityStepperProps) {
  const blocked = useWriteBlocked();
  const disabled = disabledProp || (write && blocked !== null);
  const [editing, setEditing] = useState(false);
  const [draft, setDraft] = useState(String(value));
  const inputRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    if (editing) inputRef.current?.select();
  }, [editing]);

  const clamp = (v: number) => Math.min(max, Math.max(min, Math.round(v * 1000) / 1000));
  const commit = () => {
    const parsed = Number(draft.replace(',', '.'));
    if (Number.isFinite(parsed) && parsed !== value) onChange(clamp(parsed));
    setEditing(false);
  };

  return (
    <div className={styles.stepper} title={write && blocked ? blocked : undefined} role="group" aria-label={`${itemName}, ${format(value)}`}>
      <button
        type="button"
        className={styles.btn}
        aria-label={`Decrease ${itemName.toLowerCase()}`}
        disabled={disabled || value <= min}
        onClick={() => onChange(clamp(value - step))}
      >
        <Minus size={18} strokeWidth={1.75} aria-hidden />
      </button>
      {editing ? (
        <input
          ref={inputRef}
          className={styles.input}
          inputMode="decimal"
          aria-label={`Exact amount of ${itemName.toLowerCase()}`}
          value={draft}
          onChange={(e) => setDraft(e.target.value)}
          onBlur={commit}
          onKeyDown={(e) => {
            if (e.key === 'Enter') commit();
            if (e.key === 'Escape') setEditing(false);
          }}
        />
      ) : (
        <button
          type="button"
          className={styles.value}
          aria-live="polite"
          aria-label={`${format(value)}. Enter an exact amount`}
          disabled={disabled}
          onClick={() => {
            setDraft(String(value));
            setEditing(true);
          }}
        >
          {format(value)}
        </button>
      )}
      <button
        type="button"
        className={styles.btn}
        aria-label={`Increase ${itemName.toLowerCase()}`}
        disabled={disabled || value >= max}
        onClick={() => onChange(clamp(value + step))}
      >
        <Plus size={18} strokeWidth={1.75} aria-hidden />
      </button>
    </div>
  );
}
