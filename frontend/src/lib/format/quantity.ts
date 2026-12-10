import type { Quantity, Unit } from '@/api/contract';

/** Lowercase metric abbreviations (DESIGN §14.4). Count units pluralise. */
const UNIT_SINGULAR: Record<Unit, string> = {
  G: 'g',
  KG: 'kg',
  ML: 'ml',
  L: 'l',
  PCS: 'pc',
  PACKET: 'packet',
  DOZEN: 'dozen',
  TBSP: 'tbsp',
  TSP: 'tsp',
};
const UNIT_PLURAL: Record<Unit, string> = { ...UNIT_SINGULAR, PCS: 'pcs', PACKET: 'packets' };

export const UNIT_OPTIONS: { value: Unit; label: string }[] = (Object.keys(UNIT_PLURAL) as Unit[]).map((u) => ({
  value: u,
  label: UNIT_PLURAL[u],
}));

/** Max 2 decimals, trailing zeros removed: 1.5, not 1.50. */
export function formatNumber(value: number): string {
  const rounded = Math.round(value * 100) / 100;
  return String(rounded);
}

export function unitLabel(unit: Unit, amount = 2): string {
  return amount === 1 ? UNIT_SINGULAR[unit] : UNIT_PLURAL[unit];
}

/** "200 g", "1.5 l", "6 pcs", "2 packets" */
export function formatQuantity(amount: number, unit: Unit): string {
  return `${formatNumber(amount)} ${unitLabel(unit, amount)}`;
}

export function formatQty(q: Quantity | null | undefined): string {
  return q ? formatQuantity(q.amount, q.unit) : '';
}

/** Stepper increments by unit (DESIGN §7.6). */
export function stepFor(unit: Unit | 'SERVINGS'): number {
  switch (unit) {
    case 'G':
    case 'ML':
      return 50;
    case 'KG':
    case 'L':
      return 0.25;
    default:
      return 1;
  }
}

export function formatPercent(value: number): string {
  return `${Math.round(value)}%`;
}
