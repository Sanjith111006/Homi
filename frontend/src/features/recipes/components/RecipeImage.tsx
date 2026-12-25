import { useState } from 'react';
import { CookingPot } from 'lucide-react';
import type { Cuisine } from '@/api/contract';
import { ingredientPhoto, recipePhoto } from '@/lib/food/photos';
import { CUISINE_LABELS } from '@/lib/format/labels';
import styles from './recipes.module.css';

interface RecipeImageProps {
  imageUrl: string | null;
  cuisine: Cuisine;
  name: string;
  /** Shown as a collage when there is no photo of the dish. */
  ingredients?: string[];
}

/**
 * The household's own photo, else HOMI's photo of that dish, else its main ingredients, else the cuisine initials
 * (DESIGN §6.3).
 */
export function RecipeImage({ imageUrl, cuisine, name, ingredients = [] }: RecipeImageProps) {
  const [failed, setFailed] = useState<string[]>([]);
  const src = [imageUrl, recipePhoto(name)].find((s) => s && !failed.includes(s));
  const parts = src ? [] : ingredients.map(ingredientPhoto).filter((s): s is string => Boolean(s) && !failed.includes(s as string));
  const collage = Array.from(new Set(parts)).slice(0, parts.length >= 4 ? 4 : 1);
  const fail = (s: string) => setFailed((f) => [...f, s]);
  const initials = CUISINE_LABELS[cuisine]
    .split(/\s+/)
    .map((w) => w[0])
    .join('')
    .slice(0, 2)
    .toUpperCase();
  return (
    <div className={styles.image}>
      {src ? (
        <img src={src} alt="" loading="lazy" onError={() => fail(src)} />
      ) : collage.length ? (
        <div className={collage.length > 1 ? styles.collage : styles.single} aria-hidden>
          {collage.map((s) => (
            <img key={s} src={s} alt="" loading="lazy" onError={() => fail(s)} />
          ))}
        </div>
      ) : (
        <span className={styles.initials} aria-hidden>
          {initials}
        </span>
      )}
      <span className="visually-hidden">{src ? `Photo of ${name}` : ''}</span>
    </div>
  );
}

/** Row-sized photo of a dish, or a pot when HOMI has none. Decorative: the name is next to it. */
export function RecipeThumb({ name }: { name: string }) {
  const src = recipePhoto(name);
  const [failed, setFailed] = useState(false);
  return (
    <span className={styles.thumb} aria-hidden>
      {src && !failed ? <img src={src} alt="" loading="lazy" onError={() => setFailed(true)} /> : <CookingPot size={20} strokeWidth={1.75} />}
    </span>
  );
}
