import type { ReactNode } from 'react';
import type { ClothingItem, Occasion } from '@/api/contract';
import { Card } from '@/design-system';
import { CLOTHING_CATEGORY_LABELS, OCCASION_LABELS } from '@/lib/format/labels';
import { ClothingPhoto } from './ClothingPhoto';
import styles from './wardrobe.module.css';

/** Outfit card (DESIGN §7.12): 2–4 photos in a row, occasion label, actions. */
export function OutfitCard({ items, occasion, meta, actions, as = 'li' }: { items: ClothingItem[]; occasion: Occasion; meta?: ReactNode; actions?: ReactNode; as?: 'li' | 'div' }) {
  const names = items.map((i) => i.name ?? CLOTHING_CATEGORY_LABELS[i.category]).join(', ');
  return (
    <Card as={as}>
      <div className={styles.outfitCard}>
        <div className={styles.outfitPhotos} role="img" aria-label={`Outfit: ${names}`}>
          {items.slice(0, 4).map((i) => (
            <ClothingPhoto key={i.id} item={i} size={24} />
          ))}
        </div>
        <div>
          <p className="t-strong" style={{ margin: 0 }}>
            {OCCASION_LABELS[occasion]}
          </p>
          <p className="t-small t-secondary" style={{ margin: 0 }}>
            {names}
          </p>
          {meta}
        </div>
        {actions ? <div className={styles.outfitActions}>{actions}</div> : null}
      </div>
    </Card>
  );
}
