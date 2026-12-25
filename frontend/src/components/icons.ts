import {
  AirVent,
  Apple,
  Bot,
  Carrot,
  Cookie,
  Croissant,
  CupSoda,
  Fan,
  Fish,
  Flame,
  Footprints,
  Glasses,
  Layers,
  Lightbulb,
  Milk,
  Package,
  Plug,
  Shirt,
  Snowflake,
  Soup,
  WashingMachine,
  Wheat,
  type LucideIcon,
} from 'lucide-react';
import type { ClothingCategory, DeviceType, IngredientCategory } from '@/api/contract';

/** Leading icon on pantry rows (DESIGN §7.12). */
export const INGREDIENT_CATEGORY_ICONS: Record<IngredientCategory, LucideIcon> = {
  VEGETABLES: Carrot,
  FRUITS: Apple,
  DAIRY: Milk,
  GRAINS_PULSES: Wheat,
  SPICES: Flame,
  MEAT_SEAFOOD: Fish,
  BAKERY: Croissant,
  SNACKS: Cookie,
  BEVERAGES: CupSoda,
  CONDIMENTS: Soup,
  FROZEN: Snowflake,
  OTHER: Package,
};

/** Shown when a clothing item has no photo (DESIGN §6.3). */
export const CLOTHING_CATEGORY_ICONS: Record<ClothingCategory, LucideIcon> = {
  TOP: Shirt,
  BOTTOM: Layers,
  DRESS: Shirt,
  KURTA_SET: Shirt,
  OUTERWEAR: Layers,
  FOOTWEAR: Footprints,
  ACCESSORY: Glasses,
};

export const DEVICE_TYPE_ICONS: Record<DeviceType, LucideIcon> = {
  LIGHT: Lightbulb,
  PLUG: Plug,
  FAN: Fan,
  AC: AirVent,
  ROBOT_VACUUM: Bot,
  WASHING_MACHINE: WashingMachine,
};
