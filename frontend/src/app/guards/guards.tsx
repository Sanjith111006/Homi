import type { ReactNode } from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '../providers/AuthProvider';
import { AppLoading } from '../shell/AppLoading';

/** Guards from ARCHITECTURE §5.4. Real enforcement is always on the server. */

/** S1–S3: logged-in users go to Home (or onboarding when they have no household). */
export function PublicOnly({ children }: { children: ReactNode }) {
  const { status, me, meLoading } = useAuth();
  const location = useLocation();
  if (status === 'starting' || meLoading) return <AppLoading />;
  if (status === 'authenticated' && me) {
    const next = safeNext(new URLSearchParams(location.search).get('next'));
    return <Navigate to={!me.household ? '/onboarding/household' : (next ?? '/home')} replace />;
  }
  return <>{children}</>;
}

/** Not logged in → login, then back to the requested URL. */
export function RequireAuth({ children }: { children: ReactNode }) {
  const { status, me, meLoading } = useAuth();
  const location = useLocation();
  if (status === 'starting' || meLoading) return <AppLoading />;
  if (status !== 'authenticated' || !me) {
    const next = `${location.pathname}${location.search}`;
    return <Navigate to={`/login?next=${encodeURIComponent(next)}`} replace />;
  }
  return <>{children}</>;
}

/** All app screens: no household → S4. */
export function RequireHousehold({ children }: { children: ReactNode }) {
  const { me } = useAuth();
  if (!me?.household) return <Navigate to="/onboarding/household" replace />;
  return <>{children}</>;
}

/** S4 is only for users without a household. */
export function RequireNoHousehold({ children }: { children: ReactNode }) {
  const { me } = useAuth();
  if (me?.household) return <Navigate to="/home" replace />;
  return <>{children}</>;
}

/** Only same-app paths are allowed as a post-login target (no open redirects). */
export function safeNext(next: string | null): string | null {
  if (!next || !next.startsWith('/') || next.startsWith('//') || next.startsWith('/\\')) return null;
  return next;
}
