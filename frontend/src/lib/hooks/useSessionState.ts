import { useState } from 'react';

/**
 * UI state that persists during the session (DESIGN §8.6: My Day date, Pantry and Recipe filters).
 * Kept in module memory, not browser storage, so nothing personal is written to disk.
 */
const memory = new Map<string, unknown>();

export function useSessionState<T>(key: string, initial: T): [T, (value: T | ((prev: T) => T)) => void] {
  const [value, setValue] = useState<T>(() => (memory.has(key) ? (memory.get(key) as T) : initial));
  const set = (next: T | ((prev: T) => T)) => {
    setValue((prev) => {
      const resolved = typeof next === 'function' ? (next as (p: T) => T)(prev) : next;
      memory.set(key, resolved);
      return resolved;
    });
  };
  return [value, set];
}

export function clearSessionState(): void {
  memory.clear();
}
