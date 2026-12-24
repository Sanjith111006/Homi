import styles from './forms.module.css';

/** At the top of a form, only when 3 or more fields need fixing (DESIGN §9.3). */
export function FormErrorSummary({ count }: { count: number }) {
  if (count < 3) return null;
  return (
    <p className={styles.summary} role="alert">
      Fix {count} fields before saving.
    </p>
  );
}
