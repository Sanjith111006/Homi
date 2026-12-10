import { Link } from 'react-router-dom';
import { buttonClassName } from '@/design-system';
import { useDocumentTitle } from '@/lib/hooks/useDocumentTitle';
import { useAuth } from '../providers/AuthProvider';
import { AppLoading } from './AppLoading';
import { AppShell } from './AppShell';
import styles from './NotFound.module.css';

/** S33: inside the app shell when signed in (DESIGN §15.11), standalone otherwise. */
export function NotFoundRoute() {
  const { status, me, meLoading } = useAuth();
  if (status === 'starting' || meLoading) return <AppLoading />;
  const inApp = status === 'authenticated' && Boolean(me?.household);
  const content = <NotFoundContent homePath={inApp ? '/home' : status === 'authenticated' ? '/onboarding/household' : '/'} />;
  return inApp ? <AppShell>{content}</AppShell> : <main className={styles.standalone}>{content}</main>;
}

function NotFoundContent({ homePath }: { homePath: string }) {
  useDocumentTitle('Page not found');
  return (
    <div className={styles.wrap}>
      <h1 className="t-display">Page not found</h1>
      <p className="t-body t-secondary">This page doesn't exist or has moved.</p>
      <Link to={homePath} className={buttonClassName('primary', 'lg')}>
        Go to Home
      </Link>
    </div>
  );
}
