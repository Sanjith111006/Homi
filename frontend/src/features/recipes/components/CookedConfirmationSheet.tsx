import { useEffect, useRef, useState } from 'react';
import { Button, InlineError, QuantityStepper, Sheet, SkeletonRows, useToast } from '@/design-system';
import { useActionResult } from '@/lib/actions/useActionResult';
import { errorMessage } from '@/lib/errors/messages';
import { formatQuantity, stepFor } from '@/lib/format/quantity';
import { newId } from '@/lib/ids';
import { useRestocksAutomatically } from '../useRestocksAutomatically';
import { useConfirmCooked, useDeductionPreview } from '../api/queries';
import styles from './recipes.module.css';

/**
 * S19 "Update pantry?" (R4/R5). Editable deductions; "Skip" confirms cooking without deducting.
 * Deducting more than you have is allowed down to 0 (PRD §13.3); the server warns.
 */
export function CookedConfirmationSheet({ mealPlanId, onClose }: { mealPlanId: string | null; onClose: () => void }) {
  const toast = useToast();
  const showResult = useActionResult();
  const preview = useDeductionPreview(mealPlanId);
  const confirm = useConfirmCooked();
  const restocks = useRestocksAutomatically();
  const [amounts, setAmounts] = useState<Record<string, number>>({});
  const key = useRef(newId());

  useEffect(() => {
    if (!mealPlanId) return;
    key.current = newId();
  }, [mealPlanId]);

  useEffect(() => {
    if (!preview.data) return;
    setAmounts(Object.fromEntries(preview.data.lines.map((l) => [l.ingredient.id, l.deduct.amount])));
  }, [preview.data]);

  const submit = async (skip: boolean) => {
    if (!mealPlanId || !preview.data) return;
    const deductions = skip
      ? []
      : preview.data.lines
          .filter((l) => (amounts[l.ingredient.id] ?? 0) > 0)
          .map((l) => ({ ingredientId: l.ingredient.id, quantity: { amount: amounts[l.ingredient.id], unit: l.deduct.unit } }));
    try {
      const result = await confirm.mutateAsync({ id: mealPlanId, key: key.current, deductions });
      showResult(result, skip ? 'Marked as cooked' : 'Pantry updated', { itemIds: [mealPlanId] });
      onClose();
    } catch (e) {
      toast.show({ message: errorMessage(e), tone: 'error' });
    }
  };

  return (
    <Sheet
      open={Boolean(mealPlanId)}
      onOpenChange={(o) => !o && onClose()}
      title="Update pantry?"
      description="Adjust what you used. HOMI takes it from the items that expire first."
      footer={
        <div style={{ display: 'flex', gap: 'var(--space-3)', width: '100%' }}>
          <Button variant="secondary" write disabled={confirm.isPending} onClick={() => void submit(true)} style={{ flex: 1 }}>
            Skip
          </Button>
          <Button variant="primary" write loading={confirm.isPending} disabled={!preview.data} onClick={() => void submit(false)} style={{ flex: 2 }}>
            Update pantry
          </Button>
        </div>
      }
    >
      {preview.isPending ? (
        <SkeletonRows count={4} leading={false} />
      ) : preview.error ? (
        <InlineError message={errorMessage(preview.error)} onRetry={() => void preview.refetch()} />
      ) : preview.data.lines.length === 0 ? (
        <p className="t-body t-secondary">None of this recipe's ingredients are in your pantry, so there is nothing to update.</p>
      ) : (
        <div role="list" aria-label="Ingredients to deduct">
          {preview.data.lines.map((l) => {
            const value = amounts[l.ingredient.id] ?? 0;
            const have = l.currentlyHave;
            const left = have && have.unit === l.deduct.unit ? Math.max(0, have.amount - value) : null;
            return (
              <div role="listitem" key={l.ingredient.id} className={styles.deductRow}>
                <div className={styles.deductInfo}>
                  <span className="t-strong">{l.ingredient.name}</span>
                  <span className="t-small t-secondary">
                    {l.state === 'CHECK_QUANTITY'
                      ? 'Units differ. Enter the amount you used.'
                      : left !== null
                        ? left === 0 && value > 0
                          ? restocks
                            ? 'Used up. HOMI adds it to your Shopping list.'
                            : 'Used up after this'
                          : `${formatQuantity(left, l.deduct.unit)} left after this`
                        : have
                          ? `You have ${formatQuantity(have.amount, have.unit)}`
                          : ''}
                  </span>
                </div>
                <QuantityStepper
                  value={value}
                  onChange={(v) => setAmounts((a) => ({ ...a, [l.ingredient.id]: v }))}
                  step={stepFor(l.deduct.unit)}
                  min={0}
                  itemName={l.ingredient.name}
                  format={(v) => formatQuantity(v, l.deduct.unit)}
                />
              </div>
            );
          })}
        </div>
      )}
    </Sheet>
  );
}
