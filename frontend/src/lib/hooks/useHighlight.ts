import { useCallback, useEffect, useState } from 'react';

/**
 * After create or undo: scrolls the item into view and highlights it for 1 s (DESIGN §9.4, §11.3).
 * Rows render `id={highlightDomId(id)}` and `highlighted={highlightedId === id}`.
 */
export function highlightDomId(id: string): string {
  return `item-${id}`;
}

export function useHighlight() {
  const [highlightedId, setHighlightedId] = useState<string | null>(null);
  useEffect(() => {
    if (!highlightedId) return;
    const el = document.getElementById(highlightDomId(highlightedId));
    el?.scrollIntoView({ block: 'center', behavior: window.matchMedia('(prefers-reduced-motion: reduce)').matches ? 'auto' : 'smooth' });
    const t = setTimeout(() => setHighlightedId(null), 1000);
    return () => clearTimeout(t);
  }, [highlightedId]);
  const highlight = useCallback((id: string) => setHighlightedId(id), []);
  return { highlightedId, highlight };
}
