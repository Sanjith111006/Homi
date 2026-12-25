import { CircleCheck, CircleMinus } from 'lucide-react';
import styles from './wardrobe.module.css';

/** Why an outfit suits the request, and what speaks against it. */
export function ProsAndCons({ pros, cons }: { pros: string[]; cons: string[] }) {
  return (
    <div className={styles.prosCons}>
      <div>
        <p className="t-label">Pros</p>
        <ul aria-label="Pros">
          {pros.map((p) => (
            <li key={p}>
              <CircleCheck className="t-success" size={16} strokeWidth={1.75} aria-hidden />
              {p}
            </li>
          ))}
        </ul>
      </div>
      <div>
        <p className="t-label">Cons</p>
        <ul aria-label="Cons">
          {cons.map((c) => (
            <li key={c}>
              <CircleMinus className="t-attention" size={16} strokeWidth={1.75} aria-hidden />
              {c}
            </li>
          ))}
        </ul>
      </div>
    </div>
  );
}
