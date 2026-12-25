import { ImagePlus } from 'lucide-react';
import type { ClothingCategory, WardrobeGap } from '@/api/contract';
import { Button, SectionHeading } from '@/design-system';
import { CLOTHING_CATEGORY_ICONS } from '@/components/icons';
import styles from './wardrobe.module.css';

/** Clothes that would give better options, each with a button that starts the upload. */
export function WorthAdding({ gaps, onAdd }: { gaps: WardrobeGap[]; onAdd: (category: ClothingCategory) => void }) {
  if (!gaps.length) return null;
  return (
    <section aria-labelledby="worth-adding">
      <SectionHeading id="worth-adding" title="Worth adding to your wardrobe" />
      <ul className={styles.gaps}>
        {gaps.map((g) => {
          const Icon = CLOTHING_CATEGORY_ICONS[g.category];
          return (
            <li key={g.title}>
              <Icon size={24} strokeWidth={1.5} aria-hidden />
              <div className={styles.weatherText}>
                <span className="t-strong">{g.title}</span>
                <span className="t-small t-secondary">{g.reason}</span>
              </div>
              <Button variant="secondary" icon={ImagePlus} aria-label={`Upload: ${g.title}`} onClick={() => onAdd(g.category)}>
                Upload
              </Button>
            </li>
          );
        })}
      </ul>
    </section>
  );
}
