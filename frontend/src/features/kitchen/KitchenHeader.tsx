import type { ReactNode } from 'react';
import { PageHeader, TabLinks, type MenuItem } from '@/design-system';
import { PageMenu } from '@/components/PageMenu';
import { NotificationBell } from '@/features/notifications';
import { useShoppingCount } from '@/features/shopping';

interface KitchenHeaderProps {
  /** Tab name for the browser title ("Pantry · HOMI"). */
  documentTitle: string;
  actions?: ReactNode;
  /** Extra items above "Refresh" in the header's overflow menu. */
  menuItems?: MenuItem[];
  primaryAction?: ReactNode;
  children?: ReactNode;
}

/** "Kitchen" page header with the sub-tabs directly below (DESIGN §8.3, §15.5). */
export function KitchenHeader({ documentTitle, actions, menuItems, primaryAction, children }: KitchenHeaderProps) {
  const shoppingCount = useShoppingCount();
  return (
    <PageHeader
      title="Kitchen"
      documentTitle={documentTitle}
      actions={
        <>
          {actions}
          <NotificationBell />
          <PageMenu label={`${documentTitle} options`} items={menuItems} />
        </>
      }
      primaryAction={primaryAction}
    >
      <TabLinks
        label="Kitchen"
        links={[
          { to: '/kitchen/pantry', label: 'Pantry' },
          { to: '/kitchen/recipes', label: 'Recipes', end: true },
          { to: '/kitchen/shopping', label: 'Shopping', count: shoppingCount || undefined },
          { to: '/kitchen/meals', label: 'Meal plan' },
        ]}
      />
      {children}
    </PageHeader>
  );
}
