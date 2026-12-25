import type { ClothingItem } from '@/api/contract';
import { CLOTHING_CATEGORY_LABELS, COLOUR_LABELS } from '@/lib/format/labels';

/** The user's name for a garment, else what HOMI recognised: "Denim jacket", "Navy top". */
export function itemName(item: ClothingItem): string {
  return item.name ?? item.garmentType ?? `${COLOUR_LABELS[item.colour]} ${CLOTHING_CATEGORY_LABELS[item.category].toLowerCase()}`;
}

/** The tags in one line: "Navy, plain · Casual, Party · Light". */
export function tagLine(parts: (string | null | undefined)[]): string {
  return parts.filter(Boolean).join(' · ');
}
