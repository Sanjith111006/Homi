import { useEffect, useRef, useState } from 'react';
import type { ShoppingItem, Unit } from '@/api/contract';
import { Button, NumberUnitField, Sheet, useToast } from '@/design-system';
import { ExpiryField } from '@/components/forms/pickers';
import { useToday } from '@/app/hooks/useToday';
import { useActionResult } from '@/lib/actions/useActionResult';
import { errorMessage } from '@/lib/errors/messages';
import { UNIT_OPTIONS } from '@/lib/format/quantity';
import { newId } from '@/lib/ids';
import { useCompleteShopping } from '../api/queries';
import styles from './shopping.module.css';

interface Line {
  amount: string;
  unit: Unit;
  expiry: string | null;
}

/** S23 Restock confirmation (J3, R9): bought items go into the pantry with quantity and expiry. */
export function RestockSheet({ items, open, onOpenChange }: { items: ShoppingItem[]; open: boolean; onOpenChange: (o: boolean) => void }) {
  const today = useToday();
  const toast = useToast();
  const showResult = useActionResult();
  const complete = useCompleteShopping();
  const [lines, setLines] = useState<Record<string, Line>>({});
  const [errors, setErrors] = useState<Record<string, string>>({});
  const key = useRef(newId());
  const wasOpen = useRef(false);

  useEffect(() => {
    const justOpened = open && !wasOpen.current;
    wasOpen.current = open;
    if (!justOpened) return;
    key.current = newId();
    setErrors({});
    setLines(
      Object.fromEntries(
        items.map((i) => [i.id, { amount: i.quantity ? String(i.quantity.amount) : '1', unit: i.quantity?.unit ?? i.ingredient?.canonicalUnit ?? 'PCS', expiry: null }]),
      ),
    );
  }, [open, items]);

  const submit = async () => {
    const next: Record<string, string> = {};
    items.forEach((i) => {
      if (i.ingredient && !(Number(lines[i.id]?.amount) > 0)) next[i.id] = 'Enter a quantity above 0';
    });
    setErrors(next);
    if (Object.keys(next).length) return;
    try {
      const result = await complete.mutateAsync({
        key: key.current,
        items: items.map((i) => ({ shoppingItemId: i.id, quantity: { amount: Number(lines[i.id]?.amount) || 1, unit: lines[i.id]?.unit ?? 'PCS' }, expiryDate: lines[i.id]?.expiry ?? null })),
      });
      showResult(result, 'Shopping done');
      onOpenChange(false);
    } catch (e) {
      toast.show({ message: errorMessage(e), tone: 'error' });
    }
  };

  return (
    <Sheet
      open={open}
      onOpenChange={onOpenChange}
      title="Add to pantry"
      description="Check the amounts you bought. Items you typed in yourself are just cleared from the list."
      onSubmit={(e) => {
        e.preventDefault();
        void submit();
      }}
      footer={
        <Button type="submit" variant="primary" fullWidth loading={complete.isPending}>
          Add to pantry
        </Button>
      }
    >
      <div>
        {items.map((i) => {
          const line = lines[i.id];
          if (!line) return null;
          const name = i.ingredient?.name ?? i.customName ?? '';
          return (
            <div key={i.id} className={styles.restockRow}>
              <span className="t-strong">{name}</span>
              {i.ingredient ? (
                <>
                  <NumberUnitField
                    label={`Quantity of ${name}`}
                    hideLabel
                    amount={line.amount}
                    onAmountChange={(amount) => setLines((l) => ({ ...l, [i.id]: { ...line, amount } }))}
                    unit={line.unit}
                    onUnitChange={(u) => setLines((l) => ({ ...l, [i.id]: { ...line, unit: u as Unit } }))}
                    units={UNIT_OPTIONS}
                    error={errors[i.id]}
                  />
                  <ExpiryField compact value={line.expiry} onChange={(expiry) => setLines((l) => ({ ...l, [i.id]: { ...line, expiry } }))} today={today} />
                </>
              ) : (
                <span className="t-small t-secondary">Cleared from the list only.</span>
              )}
            </div>
          );
        })}
      </div>
    </Sheet>
  );
}
