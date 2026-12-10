import { useState } from 'react';
import { Link } from 'react-router-dom';
import { Check, ChevronRight } from 'lucide-react';
import { buttonClassName } from '@/design-system';
import { ChoreFormSheet, useChores } from '@/features/homecare';
import { PantryItemSheet, usePantryItems } from '@/features/pantry';
import { ClothingFormSheet, useClothes } from '@/features/wardrobe';
import { useDocumentTitle } from '@/lib/hooks/useDocumentTitle';
import styles from '../components/onboarding.module.css';

type Sheet = 'pantry' | 'chore' | 'clothing' | null;

/** S5 Quick start: three optional first steps that tick off as data appears. */
export function QuickStartPage() {
  useDocumentTitle("Let's get you started");
  const [sheet, setSheet] = useState<Sheet>(null);
  const pantry = usePantryItems({});
  const chores = useChores();
  const clothes = useClothes({});
  const pantryCount = pantry.data?.totalItems ?? 0;

  const rows = [
    { key: 'pantry' as const, title: 'Add 5 things from your kitchen', sub: pantryCount ? `${Math.min(pantryCount, 5)} of 5 added` : 'Rice, milk, onions… whatever you have.', done: pantryCount >= 5 },
    { key: 'chore' as const, title: 'Add a household chore', sub: 'Like taking out the trash every evening.', done: (chores.data?.length ?? 0) > 0 },
    { key: 'clothing' as const, title: 'Add a clothing item', sub: 'A photo is optional.', done: (clothes.data?.totalItems ?? 0) > 0 },
  ];

  return (
    <main className={styles.page}>
      <div className={`${styles.inner} ${styles.narrow}`}>
        <div>
          <h1 className={styles.title}>Let's get you started</h1>
          <p className="t-body t-secondary" style={{ margin: 'var(--space-2) 0 0' }}>
            Three quick things make HOMI useful from day one. Do any, or skip for now.
          </p>
        </div>
        <ul className={styles.rows}>
          {rows.map((r) => (
            <li key={r.key}>
              <button type="button" className={styles.row} onClick={() => setSheet(r.key)}>
                <span className={`${styles.tick} ${r.done ? styles.tickDone : ''}`} aria-hidden>
                  {r.done ? <Check size={16} strokeWidth={3} /> : null}
                </span>
                <span className={styles.rowText}>
                  <span className="t-strong">
                    {r.title}
                    {r.done ? <span className="visually-hidden"> (done)</span> : null}
                  </span>
                  <span className="t-small t-secondary">{r.sub}</span>
                </span>
                <ChevronRight size={20} strokeWidth={1.75} aria-hidden />
              </button>
            </li>
          ))}
        </ul>
        <div className={styles.footer}>
          <Link to="/home" className={buttonClassName('ghost', 'lg')}>
            Skip for now
          </Link>
          <Link to="/home" className={buttonClassName('primary', 'lg')}>
            Go to Home
          </Link>
        </div>
      </div>
      <PantryItemSheet open={sheet === 'pantry'} onOpenChange={(o) => setSheet(o ? 'pantry' : null)} />
      <ChoreFormSheet open={sheet === 'chore'} onOpenChange={(o) => setSheet(o ? 'chore' : null)} />
      <ClothingFormSheet open={sheet === 'clothing'} onOpenChange={(o) => setSheet(o ? 'clothing' : null)} />
    </main>
  );
}
