import { useRef, type ClipboardEvent, type KeyboardEvent } from 'react';
import styles from './onboarding.module.css';

const LENGTH = 6;
const ALLOWED = /[A-Z0-9]/;

/** DESIGN §15.1: 6 boxes, auto-advance, paste support, uppercase. One group label for screen readers. */
export function CodeInput({ value, onChange, invalid, labelledBy, describedBy }: { value: string; onChange: (v: string) => void; invalid?: boolean; labelledBy: string; describedBy?: string }) {
  const refs = useRef<(HTMLInputElement | null)[]>([]);
  const chars = Array.from({ length: LENGTH }, (_, i) => value[i] ?? '');

  const setAt = (i: number, ch: string) => {
    const next = chars.slice();
    next[i] = ch;
    onChange(next.join('').slice(0, LENGTH));
  };

  const fill = (text: string, from: number) => {
    const clean = text.toUpperCase().split('').filter((c) => ALLOWED.test(c));
    if (!clean.length) return;
    const next = chars.slice();
    clean.forEach((c, k) => {
      if (from + k < LENGTH) next[from + k] = c;
    });
    onChange(next.join(''));
    refs.current[Math.min(from + clean.length, LENGTH - 1)]?.focus();
  };

  const onKey = (i: number, e: KeyboardEvent<HTMLInputElement>) => {
    if (e.key === 'Backspace' && !chars[i] && i > 0) {
      e.preventDefault();
      setAt(i - 1, '');
      refs.current[i - 1]?.focus();
    } else if (e.key === 'ArrowLeft' && i > 0) refs.current[i - 1]?.focus();
    else if (e.key === 'ArrowRight' && i < LENGTH - 1) refs.current[i + 1]?.focus();
  };

  const onPaste = (i: number, e: ClipboardEvent<HTMLInputElement>) => {
    e.preventDefault();
    fill(e.clipboardData.getData('text'), i);
  };

  return (
    <div className={styles.code} role="group" aria-labelledby={labelledBy} aria-describedby={describedBy}>
      {chars.map((c, i) => (
        <input
          key={i}
          ref={(el) => {
            refs.current[i] = el;
          }}
          className={`${styles.box} ${invalid ? styles.boxInvalid : ''}`}
          value={c}
          inputMode="text"
          autoCapitalize="characters"
          autoComplete={i === 0 ? 'one-time-code' : 'off'}
          spellCheck={false}
          maxLength={LENGTH}
          aria-label={`Character ${i + 1} of ${LENGTH}`}
          aria-invalid={invalid || undefined}
          onKeyDown={(e) => onKey(i, e)}
          onPaste={(e) => onPaste(i, e)}
          onFocus={(e) => e.target.select()}
          onChange={(e) => {
            const v = e.target.value.toUpperCase();
            if (v.length > 1) return fill(v, i);
            if (v && !ALLOWED.test(v)) return;
            setAt(i, v);
            if (v && i < LENGTH - 1) refs.current[i + 1]?.focus();
          }}
        />
      ))}
    </div>
  );
}
