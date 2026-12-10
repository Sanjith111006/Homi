import { Bell } from 'lucide-react';
import { IconLink } from '@/design-system';
import { useUnreadCount } from '../api/queries';

/** Page-header bell with unread badge, on every size (DESIGN §8.2, §8.4). */
export function NotificationBell() {
  const { data: count = 0 } = useUnreadCount();
  return <IconLink icon={Bell} to="/notifications" label="Notifications" badge={count || undefined} />;
}
