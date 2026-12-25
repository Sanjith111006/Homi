import { Check, CircleDashed, CircleHelp, CircleSlash, X } from 'lucide-react';
import type { IngredientAvailability } from '@/api/contract';
import { IngredientPhoto } from '@/components/IngredientPhoto';
import { ListContainer, ListRow } from '@/design-system';
import { formatQty } from '@/lib/format/quantity';
import styles from './recipes.module.css';

const ORDER = { MISSING: 0, NOT_ENOUGH: 1, CHECK_QUANTITY: 2, AVAILABLE: 3, STAPLE: 4 } as const;

function describe(a: IngredientAvailability): string {
  switch (a.state) {
    case 'AVAILABLE':
      return 'Have';
    case 'STAPLE':
      return 'Staple';
    case 'CHECK_QUANTITY':
      return 'Check quantity';
    case 'NOT_ENOUGH':
      return a.have ? `Have ${formatQty(a.have)} · need ${formatQty(a.needed)}` : 'Not enough';
    case 'MISSING':
      return a.isEssential ? 'Missing · essential' : 'Missing';
    default:
      return '';
  }
}

/** DESIGN §7.15: Missing, Not enough, Available; status icon per §3.4. */
export function AvailabilityList({ items }: { items: IngredientAvailability[] }) {
  const sorted = [...items].sort((a, b) => ORDER[a.state] - ORDER[b.state] || a.ingredient.name.localeCompare(b.ingredient.name));
  return (
    <ListContainer label="Ingredients">
      {sorted.map((a) => {
        const Icon = a.state === 'MISSING' ? (a.isEssential ? X : CircleDashed) : a.state === 'NOT_ENOUGH' ? CircleSlash : a.state === 'CHECK_QUANTITY' ? CircleHelp : Check;
        const cls = a.state === 'MISSING' && a.isEssential ? styles.avail_MISSING_ESSENTIAL : styles[`avail_${a.state}`];
        return (
          <ListRow
            key={a.ingredient.id}
            leading={
              <span className={`${styles.availIcon} ${cls}`}>
                <Icon size={20} strokeWidth={2} aria-hidden />
              </span>
            }
            media={<IngredientPhoto name={a.ingredient.name} category={a.ingredient.category} />}
            title={a.ingredient.name}
            meta={[formatQty(a.needed), <span key="s" className={a.state === 'MISSING' && a.isEssential ? 't-danger' : undefined}>{describe(a)}</span>]}
          />
        );
      })}
    </ListContainer>
  );
}
