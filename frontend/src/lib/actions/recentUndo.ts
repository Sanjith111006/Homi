import { useSyncExternalStore } from 'react';

/** The item's overflow menu offers Undo this long, for people who missed the toast (DESIGN §13.2). */
export const RECENT_UNDO_MS = 30_000;

const entries = new Map<string, () => void>();
const listeners = new Set<() => void>();
const notify = () => listeners.forEach((l) => l());

/** Offers `undo` on these items for 30 s. Using it, or `forget`, takes it away from all of them. */
export function rememberUndo(itemIds: string[], undo: () => void): () => void {
  const forget = () => {
    clearTimeout(timer);
    itemIds.forEach((id) => entries.get(id) === run && entries.delete(id));
    notify();
  };
  const run = () => {
    forget();
    undo();
  };
  const timer = setTimeout(forget, RECENT_UNDO_MS);
  itemIds.forEach((id) => entries.set(id, run));
  notify();
  return forget;
}

export function clearRecentUndo(): void {
  entries.clear();
  notify();
}

function subscribe(listener: () => void) {
  listeners.add(listener);
  return () => void listeners.delete(listener);
}

/** Undo for this item's last action, or null after 30 s. */
export function useRecentUndo(itemId: string): (() => void) | null {
  return useSyncExternalStore(subscribe, () => entries.get(itemId) ?? null);
}
