import { Archive, CalendarCheck, CalendarRange, ChefHat, CookingPot, House, Menu, Plug, Settings, Shirt, ShoppingBasket, SprayCan, Users, type LucideIcon } from 'lucide-react';

/** Navigation structure, PRD §10.1 and DESIGN §8. Icons per DESIGN §6.2. */
export interface NavItem {
  to: string;
  label: string;
  icon: LucideIcon;
  /** Paths that also mark this item active. */
  match?: string[];
}

export const PRIMARY_TABS: NavItem[] = [
  { to: '/home', label: 'Home', icon: House },
  { to: '/day', label: 'My Day', icon: CalendarCheck },
  { to: '/kitchen/pantry', label: 'Kitchen', icon: CookingPot, match: ['/kitchen'] },
  { to: '/homecare', label: 'HomeCare', icon: SprayCan },
  { to: '/more', label: 'More', icon: Menu, match: ['/more', '/wardrobe', '/devices', '/notifications', '/household', '/settings'] },
];

export const KITCHEN_ITEMS: NavItem[] = [
  { to: '/kitchen/pantry', label: 'Pantry', icon: Archive },
  { to: '/kitchen/recipes', label: 'Recipes', icon: ChefHat },
  { to: '/kitchen/shopping', label: 'Shopping', icon: ShoppingBasket },
  { to: '/kitchen/meals', label: 'Meal plan', icon: CalendarRange },
];

export const SIDEBAR_MORE: NavItem[] = [
  { to: '/wardrobe', label: 'Wardrobe', icon: Shirt },
  { to: '/devices', label: 'Smart Home', icon: Plug },
];

export const SIDEBAR_BOTTOM: NavItem[] = [
  { to: '/household', label: 'Household', icon: Users },
  { to: '/settings', label: 'Settings', icon: Settings },
];

export function isActive(pathname: string, item: NavItem): boolean {
  const prefixes = item.match ?? [item.to];
  return prefixes.some((p) => pathname === p || pathname.startsWith(`${p}/`));
}
