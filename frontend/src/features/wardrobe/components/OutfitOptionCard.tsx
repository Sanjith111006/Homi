import type { ReactNode } from 'react';
import type { OutfitOption } from '@/api/contract';
import { Badge, Card, ProgressBar } from '@/design-system';
import { STYLE_ASPECT_LABELS } from '@/lib/format/labels';
import { ClothingPhoto } from './ClothingPhoto';
import { itemName } from './itemName';
import { ProsAndCons } from './ProsAndCons';
import styles from './wardrobe.module.css';

/** One outfit option: the clothes, how well it does on each attribute, pros and cons (DESIGN §7.12, S26). */
export function OutfitOptionCard({ option, actions }: { option: OutfitOption; actions: ReactNode }) {
  const names = option.items.map(itemName).join(', ');
  return (
    <Card as="li" className={styles.optionCard}>
      <div className={styles.optionHead}>
        <h3 className="t-h3">{option.title}</h3>
        <Badge tone={option.score >= 75 ? 'success' : option.score >= 50 ? 'info' : 'attention'}>{option.score}% match</Badge>
      </div>
      <div className={styles.outfitPhotos} role="img" aria-label={`Outfit: ${names}`}>
        {option.items.slice(0, 4).map((i) => (
          <ClothingPhoto key={i.id} item={i} size={24} />
        ))}
      </div>
      <p className="t-small" style={{ margin: 0 }}>
        {names}
      </p>
      <dl className={styles.aspects}>
        {option.aspects.map((a) => (
          <div key={a.aspect}>
            <dt className="t-caption">{STYLE_ASPECT_LABELS[a.aspect]}</dt>
            <dd>
              <ProgressBar label={STYLE_ASPECT_LABELS[a.aspect]} value={a.score} />
            </dd>
          </div>
        ))}
      </dl>
      <ProsAndCons pros={option.pros} cons={option.cons} />
      <div className={styles.outfitActions}>{actions}</div>
    </Card>
  );
}
