import { Check, Circle } from 'lucide-react';
import styles from './auth.module.css';

/** PRD US-01: at least 8 characters with a letter and a number. */
export const PASSWORD_RULES = [
  { id: 'length', label: 'At least 8 characters', test: (p: string) => p.length >= 8 },
  { id: 'letter', label: 'A letter', test: (p: string) => /[A-Za-z]/.test(p) },
  { id: 'number', label: 'A number', test: (p: string) => /\d/.test(p) },
] as const;

export function passwordValid(p: string) {
  return PASSWORD_RULES.every((r) => r.test(p)) && p.length <= 72;
}

/** Live checklist under a new-password field; each rule shows an icon and words, never colour alone. */
export function PasswordRules({ value, id }: { value: string; id?: string }) {
  return (
    <ul className={styles.rules} id={id} aria-label="Password rules">
      {PASSWORD_RULES.map((r) => {
        const ok = r.test(value);
        return (
          <li key={r.id} className={ok ? styles.ruleOk : undefined}>
            {ok ? <Check size={16} strokeWidth={2} aria-hidden /> : <Circle size={16} strokeWidth={1.75} aria-hidden />}
            <span>
              {r.label}
              <span className="visually-hidden">{ok ? ': done' : ': not yet'}</span>
            </span>
          </li>
        );
      })}
    </ul>
  );
}
