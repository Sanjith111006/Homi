import { useMe } from '@/app/providers/AuthProvider';
import { useRules } from '@/features/household';

/** Whether rule R1 puts used-up items on the shopping list. Only owners can read the rules, so members get false. */
export function useRestocksAutomatically(): boolean {
  const isOwner = useMe().role === 'OWNER';
  return useRules(isOwner).data?.some((r) => r.ruleId === 'R1' && r.enabled) ?? false;
}
