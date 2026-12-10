import type { Cuisine } from '@/api/contract';
import { CUISINE_LABELS } from '@/lib/format/labels';
import styles from './recipes.module.css';

/** Recipe image, or a sunken tile with the cuisine initials, never a stock photo (DESIGN §6.3). */
export function RecipeImage({ imageUrl, cuisine, name }: { imageUrl: string | null; cuisine: Cuisine; name: string }) {
  const label = CUISINE_LABELS[cuisine];
  const initials = label
    .split(/\s+/)
    .map((w) => w[0])
    .join('')
    .slice(0, 2)
    .toUpperCase();
  return (
    <div className={styles.image}>
      {imageUrl ? <img src={imageUrl} alt="" loading="lazy" /> : <span className={styles.initials} aria-hidden>{initials}</span>}
      <span className="visually-hidden">{imageUrl ? `Photo of ${name}` : ''}</span>
    </div>
  );
}
