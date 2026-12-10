import type { ClothingColour } from '@/api/contract';

/** Garment colour swatches (data, not UI colours). Each swatch also shows its name (DESIGN §9.2). */
export const SWATCH_HEX: Record<ClothingColour, string> = {
  BLACK: '#1f1b16',
  WHITE: '#ffffff',
  GREY: '#9a948c',
  NAVY: '#1f2f55',
  BLUE: '#2f5fb3',
  LIGHT_BLUE: '#9cc3e6',
  GREEN: '#2e7d4f',
  OLIVE: '#6b6b2a',
  RED: '#c0392b',
  MAROON: '#6e1f2a',
  PINK: '#e7a1b5',
  YELLOW: '#f0c93a',
  ORANGE: '#e07b2a',
  BROWN: '#7a4f2e',
  BEIGE: '#e3d3b5',
};
