import { Suspense, type ReactNode } from 'react';
import { Link, NavLink, Outlet, useLocation } from 'react-router-dom';
import { WifiOff } from 'lucide-react';
import { Avatar, Banner, SkeletonRows } from '@/design-system';
import { useKeyboardOpen } from '@/lib/hooks/useKeyboardOpen';
import { useOnline } from '@/lib/hooks/useOnline';
import { useHasOverdueChores } from '@/features/homecare/api/queries';
// Import the query modules, not the feature barrels: a barrel would pull its forms (zod, react-hook-form) into the first download.
import { useShoppingCount } from '@/features/shopping/api/queries';
import { useHasOverdueToday } from '@/features/tasks/api/queries';
import { useMe } from '../providers/AuthProvider';
import { useToday } from '../hooks/useToday';
import { PullToRefresh } from './PullToRefresh';
import { RouteErrorBoundary } from './RouteErrorBoundary';
import { KITCHEN_ITEMS, PRIMARY_TABS, SIDEBAR_BOTTOM, SIDEBAR_MORE, isActive, type NavItem } from './navItems';
import styles from './AppShell.module.css';

/** App shell: skip link, sidebar (desktop) or bottom tab bar (mobile/tablet), offline banner (DESIGN §8, §10.3). */
export function AppShell({ children }: { children?: ReactNode }) {
  const online = useOnline();
  const location = useLocation();
  return (
    <>
      <a href="#main" className={styles.skip}>
        Skip to main content
      </a>
      <PullToRefresh />
      <div className={styles.shell}>
        <Sidebar />
        <main id="main" tabIndex={-1} className={styles.main}>
          {!online ? (
            <div className={styles.offline}>
              <Banner tone="info" icon={WifiOff} fullBleed>
                You're offline. Changes won't be saved.
              </Banner>
            </div>
          ) : null}
          <RouteErrorBoundary key={location.pathname}>
            <Suspense fallback={<PageFallback />}>
              {children ?? <Outlet />}
            </Suspense>
          </RouteErrorBoundary>
        </main>
      </div>
      <BottomTabBar />
    </>
  );
}

function PageFallback() {
  return (
    <div style={{ paddingTop: 72 }}>
      <SkeletonRows count={5} />
    </div>
  );
}

function BottomTabBar() {
  const { pathname } = useLocation();
  const today = useToday();
  const overdueTasks = useHasOverdueToday(today);
  const overdueChores = useHasOverdueChores(today);
  const hasOverdue = overdueTasks || overdueChores;
  const keyboardOpen = useKeyboardOpen();
  if (keyboardOpen) return null;
  return (
    <nav className={styles.tabbar} aria-label="Main">
      {PRIMARY_TABS.map((item) => {
        const active = isActive(pathname, item);
        const Icon = item.icon;
        const showDot = item.to === '/day' && hasOverdue;
        return (
          <Link key={item.to} to={item.to} className={`${styles.tab} ${active ? styles.tabActive : ''}`} aria-current={active ? 'page' : undefined}>
            <span className={styles.tabIcon}>
              <Icon size={24} strokeWidth={1.75} aria-hidden />
              {showDot ? <span className={styles.dangerDot} aria-hidden /> : null}
            </span>
            <span>
              {item.label}
              {showDot ? <span className="visually-hidden">, has overdue items</span> : null}
            </span>
          </Link>
        );
      })}
    </nav>
  );
}

function SidebarLink({ item, sub, count }: { item: NavItem; sub?: boolean; count?: number }) {
  const { pathname } = useLocation();
  const active = sub ? pathname === item.to || pathname.startsWith(`${item.to}/`) : isActive(pathname, item);
  const Icon = item.icon;
  return (
    <NavLink to={item.to} className={`${styles.navItem} ${sub ? styles.sub : ''} ${active ? styles.navActive : ''}`} aria-current={active ? 'page' : undefined}>
      {!sub ? <Icon size={20} strokeWidth={1.75} aria-hidden /> : null}
      {item.label}
      {count ? (
        <span className={styles.count} aria-label={`${count} to buy`}>
          {count}
        </span>
      ) : null}
    </NavLink>
  );
}

function Sidebar() {
  const me = useMe();
  const shoppingCount = useShoppingCount();
  return (
    <nav className={styles.sidebar} aria-label="Main">
      <div className={styles.brand}>
        <Link to="/home" className={styles.wordmark}>
          HOMI
        </Link>
        <p className={styles.household}>{me.household?.name}</p>
      </div>
      <ul className={styles.navList}>
        {PRIMARY_TABS.filter((t) => t.to !== '/more').map((item) => (
          <li key={item.to}>
            <SidebarLink item={item} />
            {item.to === '/kitchen/pantry' ? (
              <ul className={styles.navList}>
                {KITCHEN_ITEMS.map((k) => (
                  <li key={k.to}>
                    <SidebarLink item={k} sub count={k.to === '/kitchen/shopping' ? shoppingCount : undefined} />
                  </li>
                ))}
              </ul>
            ) : null}
          </li>
        ))}
      </ul>
      <div className={styles.divider} />
      <ul className={styles.navList}>
        {SIDEBAR_MORE.map((item) => (
          <li key={item.to}>
            <SidebarLink item={item} />
          </li>
        ))}
      </ul>
      <div className={styles.spacer} />
      <ul className={styles.navList}>
        {SIDEBAR_BOTTOM.map((item) => (
          <li key={item.to}>
            <SidebarLink item={item} />
          </li>
        ))}
      </ul>
      <Link to="/settings" className={styles.user}>
        <Avatar name={me.name} colourIndex={me.colourIndex} size={32} decorative />
        <span className={styles.userName}>{me.name}</span>
      </Link>
    </nav>
  );
}
