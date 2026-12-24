import { createContext, useContext, type ReactNode } from 'react';

const WriteGuardContext = createContext<string | null>(null);

/**
 * Turns off every control that saves something, with the reason as its tooltip (DESIGN §10.3, offline).
 * Buttons that submit, ticks and switches follow it by default; others opt in with `write`.
 */
export function WriteGuard({ reason, children }: { reason: string | null; children: ReactNode }) {
  return <WriteGuardContext.Provider value={reason}>{children}</WriteGuardContext.Provider>;
}

/** Why saving is not possible right now, or null when it is. */
export function useWriteBlocked(): string | null {
  return useContext(WriteGuardContext);
}
