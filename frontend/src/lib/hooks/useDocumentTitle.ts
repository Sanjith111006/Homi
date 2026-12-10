import { useEffect } from 'react';

/** "Pantry · HOMI" (DESIGN §13.3). Pages with a PageHeader get this automatically. */
export function useDocumentTitle(title: string) {
  useEffect(() => {
    document.title = title ? `${title} · HOMI` : 'HOMI';
  }, [title]);
}
