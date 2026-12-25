import type { ReactNode } from 'react';
import { PageHeader, TabLinks } from '@/design-system';
import { PageMenu } from '@/components/PageMenu';
import { NotificationBell } from '@/features/notifications';

/** S24–S27 and S34 share one header with tabs Items · Outfits · Travel · Saved (DESIGN §15.6). */
export function WardrobeHeader({ documentTitle, primaryAction }: { documentTitle: string; primaryAction?: ReactNode }) {
  return (
    <PageHeader title="Wardrobe" documentTitle={documentTitle} actions={
        <>
          <NotificationBell />
          <PageMenu />
        </>
      } primaryAction={primaryAction}>
      <TabLinks
        label="Wardrobe"
        links={[
          { to: '/wardrobe', label: 'Items', end: true },
          { to: '/wardrobe/outfits', label: 'Outfits' },
          { to: '/wardrobe/travel', label: 'Travel' },
          { to: '/wardrobe/saved', label: 'Saved' },
        ]}
      />
    </PageHeader>
  );
}
