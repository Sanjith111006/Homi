import { useState } from 'react';
import * as Popover from '@radix-ui/react-popover';
import { Lock } from 'lucide-react';
import { Tooltip } from '../Tooltip';
import { useWriteBlocked } from '../WriteGuard';
import styles from './Checkbox.module.css';

export interface CheckboxProps {
  checked: boolean;
  onChange: (checked: boolean) => void;
  /** Accessible name including title and due info, e.g. "Wash clothes, due 8:00 PM" (DESIGN §13.4). */
  label: string;
  disabled?: boolean;
  /** Locked dependent step (DESIGN §7.4). */
  locked?: boolean;
  /** Shown when a locked box is tapped: "Finish 'Wash' first". */
  lockedHint?: string;
  /** Lets a parent row shake on a locked tap. */
  onLockedTap?: () => void;
}

function CheckMark() {
  return (
    <svg width="16" height="16" viewBox="0 0 16 16" aria-hidden>
      <path className={styles.check} d="M3.5 8.5l3 3 6-7" fill="none" stroke="currentColor" strokeWidth="2.25" strokeLinecap="round" strokeLinejoin="round" />
    </svg>
  );
}

/** The "tick": HOMI's most-used control (DESIGN §7.4). 24px box, 44px target. */
export function Checkbox({ checked, onChange, label, disabled, locked, lockedHint, onLockedTap }: CheckboxProps) {
  const [shaking, setShaking] = useState(false);
  const [hintOpen, setHintOpen] = useState(false);
  const blocked = useWriteBlocked();

  if (locked) {
    return (
      <Popover.Root open={hintOpen} onOpenChange={setHintOpen}>
        <Popover.Trigger asChild>
          <button
            type="button"
            className={`${styles.target} ${styles.lockTrigger}`}
            aria-label={`${label}, locked${lockedHint ? `, ${lockedHint.toLowerCase()}` : ''}`}
            aria-disabled="true"
            onClick={() => {
              setShaking(true);
              onLockedTap?.();
              setTimeout(() => setShaking(false), 220);
            }}
          >
            <span className={`${styles.box} ${styles.locked} ${shaking ? styles.shake : ''}`}>
              <Lock size={14} strokeWidth={2} aria-hidden />
            </span>
          </button>
        </Popover.Trigger>
        {lockedHint ? (
          <Popover.Portal>
            <Popover.Content side="top" sideOffset={4} className={styles.hint} onOpenAutoFocus={(e) => e.preventDefault()}>
              {lockedHint}
            </Popover.Content>
          </Popover.Portal>
        ) : null}
      </Popover.Root>
    );
  }

  const box = (
    <label className={styles.target}>
      <input
        type="checkbox"
        className={styles.input}
        checked={checked}
        disabled={disabled || blocked !== null}
        aria-label={label}
        onChange={(e) => onChange(e.target.checked)}
      />
      <span className={styles.box}>
        <CheckMark />
      </span>
    </label>
  );
  return blocked ? <Tooltip content={blocked}>{box}</Tooltip> : box;
}
