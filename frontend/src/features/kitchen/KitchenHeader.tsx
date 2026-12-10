import type { ReactNode } from 'react';
import { PageHeader, TabLinks } from '@/design-system';
import { NotificationBell } from '@/features/notifications';
import { useShoppingCount } from '@/features/shopping';

interface KitchenHeaderProps {
  /** Tab name for the browser title ("Pantry · HOMI"). */
  documentTitle: string;
  actions?: ReactNode;
  primaryAction?: ReactNode;
  children?: ReactNode;
}

/** "Kitchen" page header with the sub-tabs directly below (DESIGN §8.3, §15.5). */
export function KitchenHeader({ documentTitle, actions, primaryAction, children }: KitchenHeaderProps) {
  const shoppingCount = useShoppingCount();
  return (
    <PageHeader
      title="Kitchen"
      documentTitle={documentTitle}
      actions={
        <>
          {actions}
          <NotificationBell />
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
