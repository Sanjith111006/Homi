import { RotateCw } from 'lucide-react';
import { OverflowMenu, type MenuItem } from '@/design-system';
import { useRefreshPage } from '@/lib/hooks/useRefreshPage';

/** A list page's overflow menu. "Refresh" is the non-gesture way to pull to refresh (DESIGN §13.2). */
export function PageMenu({ items = [], label = 'Page options' }: { items?: MenuItem[]; label?: string }) {
  const { refresh } = useRefreshPage();
  return <OverflowMenu label={label} items={[...items, { label: 'Refresh', icon: RotateCw, onSelect: () => void refresh() }]} />;
}
