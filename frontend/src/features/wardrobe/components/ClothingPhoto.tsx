import type { ClothingItem } from '@/api/contract';
import { CLOTHING_CATEGORY_ICONS } from '@/components/icons';
import styles from './wardrobe.module.css';

/** Square photo on a sunken tile, `contain` so the whole garment shows; category icon when missing (DESIGN §6.3). */
export function ClothingPhoto({ item, size = 32 }: { item: ClothingItem; size?: number }) {
  const Icon = CLOTHING_CATEGORY_ICONS[item.category];
  return <div className={styles.photo}>{item.thumbnailUrl ?? item.photoUrl ? <img src={item.thumbnailUrl ?? item.photoUrl ?? ''} alt="" loading="lazy" /> : <Icon size={size} strokeWidth={1.5} aria-hidden />}</div>;
}
