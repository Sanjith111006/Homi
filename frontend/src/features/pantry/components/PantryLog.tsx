import type { PantryLogEntry } from '@/api/contract';
import { Button, InlineError, SkeletonRows } from '@/design-system';
import { refName } from '@/lib/format/labels';
import { formatQuantity } from '@/lib/format/quantity';
import { formatRelativeInstant } from '@/lib/format/time';
import { usePantryLog } from '../api/queries';
import styles from './pantry.module.css';

const REASONS: Record<PantryLogEntry['reason'], string> = {
  MANUAL: 'Changed by hand',
  COOKED: 'Cooked',
  SHOPPING: 'Shopping',
  DISCARDED: 'Discarded',
  UNDO: 'Undone',
};

function change(e: PantryLogEntry) {
  return `${e.changeAmount < 0 ? '−' : '+'}${formatQuantity(Math.abs(e.changeAmount), e.unit)}`;
}

/** Who changed the amount, when and why (FR-PAN-08). */
export function PantryLog({ itemId }: { itemId: string }) {
  const log = usePantryLog(itemId);
  return (
    <section aria-labelledby="pantry-log-h" className={styles.log}>
      <h3 id="pantry-log-h" className="t-label">
        Recent changes
      </h3>
      {log.isPending ? (
        <SkeletonRows count={2} leading={false} />
      ) : !log.data ? (
        <InlineError message="Couldn't load recent changes." onRetry={() => void log.refetch()} />
      ) : log.data.items.length === 0 ? (
        <p className="t-small t-secondary">No changes yet.</p>
      ) : (
        <ul>
          {log.data.items.map((e) => (
            <li key={e.id} className={styles.logRow}>
              <span className={styles.qty}>{change(e)}</span>
              <span className="t-small t-secondary">
                {[REASONS[e.reason], e.user ? refName(e.user) : null, formatRelativeInstant(e.createdAt)].filter(Boolean).join(' · ')}
              </span>
            </li>
          ))}
        </ul>
      )}
      {log.hasNextPage ? (
        <Button type="button" variant="ghost" size="sm" loading={log.isFetchingNextPage} onClick={() => void log.fetchNextPage()}>
          Show more
        </Button>
      ) : null}
    </section>
  );
}
