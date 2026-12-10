import { useSyncExternalStore } from 'react';

export const MOBILE_QUERY = '(max-width: 599px)';
export const DESKTOP_QUERY = '(min-width: 1024px)';

/** Subscribes to a CSS media query. Breakpoints follow DESIGN §5.2. */
export function useMediaQuery(query: string): boolean {
  return useSyncExternalStore(
    (onChange) => {
      if (typeof window === 'undefined' || !window.matchMedia) return () => undefined;
      const mql = window.matchMedia(query);
      mql.addEventListener('change', onChange);
      return () => mql.removeEventListener('change', onChange);
    },
    () => (typeof window !== 'undefined' && window.matchMedia ? window.matchMedia(query).matches : false),
    () => false,
  );
}

export const useIsMobile = () => useMediaQuery(MOBILE_QUERY);
export const useIsDesktop = () => useMediaQuery(DESKTOP_QUERY);
export const useReducedMotion = () => useMediaQuery('(prefers-reduced-motion: reduce)');
