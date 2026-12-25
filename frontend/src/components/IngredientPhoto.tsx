import { useState } from 'react';
import type { IngredientCategory } from '@/api/contract';
import { INGREDIENT_CATEGORY_ICONS } from '@/components/icons';
import { ingredientPhoto } from '@/lib/food/photos';
import styles from './IngredientPhoto.module.css';

/** Small square photo of an ingredient, or its category icon when there is none (DESIGN §6.3). Decorative: the name is next to it. */
export function IngredientPhoto({ name, category }: { name: string; category: IngredientCategory }) {
  const src = ingredientPhoto(name);
  const [failed, setFailed] = useState<string | null>(null);
  const Icon = INGREDIENT_CATEGORY_ICONS[category];
  return (
    <span className={styles.photo} aria-hidden>
      {src && failed !== src ? (
        <img src={src} alt="" width={40} height={40} loading="lazy" decoding="async" onError={() => setFailed(src)} />
      ) : (
        <Icon size={20} strokeWidth={1.75} />
      )}
    </span>
  );
}
