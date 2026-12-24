import { useEffect, useRef, useState } from 'react';
import { ArrowDown, Circle, CircleAlert, Hourglass, type LucideIcon } from 'lucide-react';
import { INGREDIENT_CATEGORY_ICONS } from '@/components/icons';
import type { PantryItem } from '@/api/contract';
import { Badge, Button, ListRow, QuantityStepper, mostSevere, useToast, type Tone } from '@/design-system';
import { useActionResult } from '@/lib/actions/useActionResult';
import { errorMessage } from '@/lib/errors/messages';
import { daysBetween } from '@/lib/format/dates';
import { STORAGE_LABELS } from '@/lib/format/labels';
import { formatQuantity, stepFor } from '@/lib/format/quantity';
import { useDebouncedDelta } from '@/lib/hooks/useDebouncedDelta';
import { highlightDomId } from '@/lib/hooks/useHighlight';
import { useAdjustPantry, useDiscardBatch, useKeepBatch } from '../api/queries';
import styles from './pantry.module.css';

type StatusBadge = { tone: Tone; label: string; icon: LucideIcon };

/** DESIGN §3.4 pantry states: expiring (hourglass), expired (alert), low (arrow down), out of stock (muted). */
function statusBadges(item: PantryItem, today: string): StatusBadge[] {
  const out: StatusBadge[] = [];
  if (item.status.includes('EXPIRED')) out.push({ tone: 'danger', label: 'Expired', icon: CircleAlert });
  if (item.status.includes('EXPIRING_SOON') && item.nearestExpiryDate) {
    const days = daysBetween(today, item.nearestExpiryDate);
    out.push({ tone: 'attention', label: days <= 0 ? 'Expires today' : days === 1 ? 'Expires tomorrow' : `Expires in ${days} days`, icon: Hourglass });
  }
  if (item.status.includes('OUT_OF_STOCK')) out.push({ tone: 'neutral', label: 'Out of stock', icon: Circle });
  else if (item.status.includes('LOW_STOCK')) out.push({ tone: 'attention', label: 'Running low', icon: ArrowDown });
  return out;
}

/** Pantry row (DESIGN §7.12): name, status, inline stepper. Taps are batched into one delta (DESIGN §11.3). */
export function PantryRow({ item, today, onOpen, highlighted }: { item: PantryItem; today: string; onOpen: () => void; highlighted?: boolean }) {
  const toast = useToast();
  const showResult = useActionResult();
  const adjust = useAdjustPantry();
  const discard = useDiscardBatch();
  const keep = useKeepBatch();
  const [value, setValue] = useState(item.totalQuantity);
  const pending = useRef(0);

  useEffect(() => {
    if (pending.current === 0) setValue(item.totalQuantity);
  }, [item.totalQuantity]);

  const send = useDebouncedDelta((delta) => {
    pending.current = 0;
    adjust.mutate(
      { id: item.id, delta },
      {
        onSuccess: (result) => {
          if (result.linkedChanges || result.warnings.length) showResult(result, `Updated ${item.ingredient.name.toLowerCase()}`, { itemIds: [item.id] });
        },
        onError: (e) => {
          setValue(item.totalQuantity);
          toast.show({ message: errorMessage(e), tone: 'error' });
        },
      },
    );
  });

  const expired = item.batches.find((b) => b.status === 'EXPIRED');
  const badges = mostSevere(statusBadges(item, today));
  const CategoryIcon = INGREDIENT_CATEGORY_ICONS[item.ingredient.category];

  return (
    <ListRow
      id={highlightDomId(item.id)}
      highlighted={highlighted}
      className={styles.row}
      leading={<CategoryIcon size={20} strokeWidth={1.75} className="t-secondary" aria-hidden />}
      title={
        <button type="button" className="row-title-button" onClick={onOpen}>
          {item.ingredient.name}
        </button>
      }
      meta={[
        ...badges.map((b) => (
          <Badge key={b.label} tone={b.tone} icon={b.icon}>
            {b.label}
          </Badge>
        )),
        item.storageLocation ? STORAGE_LABELS[item.storageLocation] : null,
        expired ? (
          <span key="exp" className={styles.expiredActions}>
            <Button
              variant="ghost"
              size="sm"
              write
              loading={discard.isPending}
              onClick={() =>
                discard.mutate(expired.id, {
                  onSuccess: (r) => showResult(r, `Discarded ${formatQuantity(expired.quantity, item.unit)} ${item.ingredient.name.toLowerCase()}`, { itemIds: [item.id] }),
                  onError: (e) => toast.show({ message: errorMessage(e), tone: 'error' }),
                })
              }
            >
              Discard
            </Button>
            <Button
              variant="ghost"
              size="sm"
              write
              loading={keep.isPending}
              onClick={() =>
                keep.mutate(expired.id, {
                  onSuccess: () => toast.show({ message: 'Kept. HOMI won’t remind you about it again.', tone: 'success' }),
                  onError: (e) => toast.show({ message: errorMessage(e), tone: 'error' }),
                })
              }
            >
              Keep
            </Button>
          </span>
        ) : null,
      ]}
      trailing={
        <QuantityStepper
          write
          value={value}
          step={stepFor(item.unit)}
          min={0}
          itemName={item.ingredient.name}
          format={(v) => formatQuantity(v, item.unit)}
          onChange={(next) => {
            const delta = Math.round((next - value) * 1000) / 1000;
            if (!delta) return;
            pending.current += delta;
            setValue(next);
            send(delta);
          }}
        />
      }
    />
  );
}
