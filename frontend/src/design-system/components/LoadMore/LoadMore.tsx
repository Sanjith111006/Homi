import { useEffect, useRef } from 'react';
import { Button } from '../Button';
import { InlineError } from '../EmptyState';
import { SkeletonRows } from '../Skeleton';
import styles from './LoadMore.module.css';

export interface LoadMoreProps {
  hasMore: boolean;
  loading: boolean;
  /** The last page request failed; the items already shown stay. */
  failed?: boolean;
  onLoadMore: () => void;
}

/** End of a paginated list: loads the next page when scrolled near, with a button as the non-scroll way (DESIGN §10.1). */
export function LoadMore({ hasMore, loading, failed = false, onLoadMore }: LoadMoreProps) {
  const ref = useRef<HTMLDivElement>(null);
  const load = useRef(onLoadMore);
  load.current = onLoadMore;

  useEffect(() => {
    const el = ref.current;
    if (!el || !hasMore || loading || failed || typeof IntersectionObserver === 'undefined') return;
    const observer = new IntersectionObserver((entries) => entries.some((e) => e.isIntersecting) && load.current(), { rootMargin: '400px' });
    observer.observe(el);
    return () => observer.disconnect();
  }, [hasMore, loading, failed]);

  if (!hasMore) return null;
  return (
    <div ref={ref} className={styles.more}>
      {loading ? (
        <div aria-busy="true">
          <span className="visually-hidden" role="status">
            Loading more
          </span>
          <SkeletonRows count={2} />
        </div>
      ) : failed ? (
        <InlineError message="Couldn't load more." onRetry={onLoadMore} />
      ) : (
        <Button variant="secondary" onClick={onLoadMore}>
          Show more
        </Button>
      )}
    </div>
  );
}
