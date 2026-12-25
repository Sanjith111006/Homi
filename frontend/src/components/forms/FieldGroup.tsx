import type { ReactNode } from 'react';
import { CircleAlert } from 'lucide-react';
import styles from './forms.module.css';

/** A labelled group of chips or swatches: fieldset + legend styled like a field label (DESIGN §9.1). */
export function FieldGroup({ legend, hideLegend, optional, error, helper, children }: { legend: string; hideLegend?: boolean; optional?: boolean; error?: string; helper?: ReactNode; children: ReactNode }) {
  return (
    <fieldset className={styles.group}>
      <legend className={hideLegend ? 'visually-hidden' : styles.legend}>
        {legend}
        {optional ? <span className={styles.optional}> (optional)</span> : null}
      </legend>
      {children}
      {error ? (
        <p className={styles.error} role="alert">
          <CircleAlert size={16} strokeWidth={1.75} aria-hidden />
          {error}
        </p>
      ) : null}
      {helper ? <p className={styles.helper}>{helper}</p> : null}
    </fieldset>
  );
}
