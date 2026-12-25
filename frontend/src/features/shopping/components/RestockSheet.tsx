import { useEffect, useRef, useState } from 'react';
import type { IngredientCategory, ShoppingItem, Unit } from '@/api/contract';
import { Button, NumberUnitField, SelectField, Sheet, Toggle, useToast } from '@/design-system';
import { ExpiryField } from '@/components/forms/pickers';
import { useToday } from '@/app/hooks/useToday';
import { useActionResult } from '@/lib/actions/useActionResult';
import { errorMessage } from '@/lib/errors/messages';
import { INGREDIENT_CATEGORY_LABELS } from '@/lib/format/labels';
import { UNIT_OPTIONS } from '@/lib/format/quantity';
import { newId } from '@/lib/ids';
import { useCompleteShopping } from '../api/queries';
import styles from './shopping.module.css';

interface Line {
  amount: string;
  unit: Unit;
  expiry: string | null;
  /** Hand-typed items go into the pantry only if the user says so (ADR 0020). */
  toPantry: boolean;
  category: IngredientCategory;
}

const CATEGORY_OPTIONS = (Object.keys(INGREDIENT_CATEGORY_LABELS) as IngredientCategory[]).map((c) => ({ value: c, label: INGREDIENT_CATEGORY_LABELS[c] }));

/** S23 Restock confirmation (J3, R9): bought items go into the pantry with quantity and expiry; hand-typed ones are optional. */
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
        items.map((i) => [i.id, { amount: i.quantity ? String(i.quantity.amount) : '1', unit: i.quantity?.unit ?? i.ingredient?.canonicalUnit ?? 'PCS', expiry: null, toPantry: Boolean(i.ingredient), category: 'OTHER' }]),
      ),
    );
  }, [open, items]);

  const change = (id: string, patch: Partial<Line>) => setLines((l) => ({ ...l, [id]: { ...l[id], ...patch } }));
  const anyToPantry = items.some((i) => lines[i.id]?.toPantry);

  const submit = async () => {
    const next: Record<string, string> = {};
    items.forEach((i) => {
      if (lines[i.id]?.toPantry && !(Number(lines[i.id].amount) > 0)) next[i.id] = 'Enter a quantity above 0';
    });
    setErrors(next);
    if (Object.keys(next).length) return;
    try {
      const result = await complete.mutateAsync({
        key: key.current,
        items: items.map((i) => {
          const line = lines[i.id];
          if (!line?.toPantry) return { shoppingItemId: i.id };
          return {
            shoppingItemId: i.id,
            quantity: { amount: Number(line.amount), unit: line.unit },
            expiryDate: line.expiry ?? undefined,
            ...(i.ingredient ? {} : { addToPantry: true, category: line.category }),
          };
        }),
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
      description="Check the amounts you bought. You choose whether items you typed in yourself go into the pantry."
      onSubmit={(e) => {
        e.preventDefault();
        void submit();
      }}
      footer={
        <Button type="submit" variant="primary" fullWidth loading={complete.isPending}>
          {anyToPantry ? 'Add to pantry' : 'Clear from list'}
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
              {i.ingredient ? null : (
                <Toggle
                  checked={line.toPantry}
                  onChange={(toPantry) => change(i.id, { toPantry })}
                  write={false}
                  label={
                    <>
                      Add to pantry <span className="visually-hidden">({name})</span>
                    </>
                  }
                  description={line.toPantry ? undefined : 'Otherwise it is only cleared from the list.'}
                />
              )}
              {line.toPantry ? (
                <>
                  <NumberUnitField
                    label={`Quantity of ${name}`}
                    hideLabel
                    amount={line.amount}
                    onAmountChange={(amount) => change(i.id, { amount })}
                    unit={line.unit}
                    onUnitChange={(u) => change(i.id, { unit: u as Unit })}
                    units={UNIT_OPTIONS}
                    error={errors[i.id]}
                  />
                  {i.ingredient ? null : (
                    <SelectField
                      label={
                        <>
                          Category<span className="visually-hidden"> of {name}</span>
                        </>
                      }
                      options={CATEGORY_OPTIONS}
                      value={line.category}
                      onChange={(e) => change(i.id, { category: e.target.value as IngredientCategory })}
                    />
                  )}
                  <ExpiryField compact value={line.expiry} onChange={(expiry) => change(i.id, { expiry })} today={today} />
                </>
              ) : null}
            </div>
          );
        })}
      </div>
    </Sheet>
  );
}
