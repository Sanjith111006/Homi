import type { ClothingItem, ClothingType } from '@/api/contract';
import { CLOTHING_CATEGORY_LABELS, CLOTHING_TYPE_LABELS, COLOUR_LABELS } from '@/lib/format/labels';

/** The catch-all types, which read badly in a name. */
const PLAIN_NOUNS: Partial<Record<ClothingType, string>> = { OTHER_TOP: 'top', OTHER_JEWELLERY: 'jewellery', OTHER_ACCESSORY: 'accessory' };

function noun(item: ClothingItem): string {
  const type = item.clothingType;
  if (!type) return CLOTHING_CATEGORY_LABELS[item.category].toLowerCase();
  return PLAIN_NOUNS[type] ?? CLOTHING_TYPE_LABELS[type].toLowerCase();
}

/** The user's name for a garment, else what HOMI recognised: "Denim jacket", "Navy crop top". */
export function itemName(item: ClothingItem): string {
  return item.name ?? item.garmentType ?? `${COLOUR_LABELS[item.colour]} ${noun(item)}`;
}

/** The tags in one line: "Navy, plain · Casual, Party · Light". */
export function tagLine(parts: (string | null | undefined)[]): string {
  return parts.filter(Boolean).join(' · ');
}
