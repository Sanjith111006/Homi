import { useCallback, useState } from 'react';
import { useQueryClient } from '@tanstack/react-query';
import { useToast } from '@/design-system';

/** Reloads everything on screen. Says so only when new data arrived or loading failed (DESIGN §11.3). */
export function useRefreshPage() {
  const queryClient = useQueryClient();
  const toast = useToast();
  const [refreshing, setRefreshing] = useState(false);

  const refresh = useCallback(async () => {
    setRefreshing(true);
    const active = queryClient.getQueryCache().findAll({ type: 'active' });
    const before = new Map(active.map((q) => [q.queryHash, q.state.data]));
    try {
      await queryClient.refetchQueries({ type: 'active' });
      const failed = active.some((q) => q.state.status === 'error' || q.state.fetchStatus === 'paused');
      // Unchanged responses keep their identity (structural sharing), so a new reference means new data.
      const changed = active.some((q) => before.get(q.queryHash) !== q.state.data);
      if (failed) toast.show({ message: "Couldn't refresh. Check your connection and try again.", tone: 'error' });
      else if (changed) toast.show({ message: 'Updated', tone: 'success' });
    } finally {
      setRefreshing(false);
    }
  }, [queryClient, toast]);

  return { refresh, refreshing };
}
