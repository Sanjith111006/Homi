import { useEffect, useState } from 'react';
import { Undo2 } from 'lucide-react';
import type { Ingredient, IngredientRef, PantryItem, StorageLocation, Unit } from '@/api/contract';
import { Button, NumberUnitField, SegmentedControl, Sheet, TextField, useToast } from '@/design-system';
import { ExpiryField } from '@/components/forms/pickers';
import { useToday } from '@/app/hooks/useToday';
import { useRecentUndo } from '@/lib/actions/recentUndo';
import { useActionResult } from '@/lib/actions/useActionResult';
import { errorMessage } from '@/lib/errors/messages';
import { UNIT_OPTIONS, formatQuantity, unitLabel } from '@/lib/format/quantity';
import { useAddPantryItem, useAdjustPantry, useDeletePantryItem, useUpdatePantryItem } from '../api/queries';
import { IngredientPicker } from './IngredientPicker';
import { PantryLog } from './PantryLog';
import styles from './pantry.module.css';

type LocationValue = StorageLocation | 'NONE';

interface PantryItemSheetProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  /** Edit settings of an existing item; omit to add stock. */
  item?: PantryItem | null;
  /** Prefill the ingredient (e.g. from Quick start or a recipe). */
  presetIngredient?: IngredientRef | null;
  onSaved?: (item: PantryItem) => void;
}

interface Draft {
  ingredient: Ingredient | IngredientRef | null;
  amount: string;
  unit: Unit;
  expiry: string | null;
  threshold: string;
  location: LocationValue;
}

const EMPTY: Draft = { ingredient: null, amount: '', unit: 'PCS', expiry: null, threshold: '', location: 'NONE' };

/** S15 Pantry item form (DESIGN §15.5). The add sheet can stay open with "Add another". */
export function PantryItemSheet({ open, onOpenChange, item, presetIngredient, onSaved }: PantryItemSheetProps) {
  const today = useToday();
  const toast = useToast();
  const showResult = useActionResult();
  const add = useAddPantryItem();
  const update = useUpdatePantryItem();
  const adjust = useAdjustPantry();
  const del = useDeletePantryItem();
  const [draft, setDraft] = useState<Draft>(EMPTY);
  const [errors, setErrors] = useState<{ ingredient?: string; amount?: string; threshold?: string }>({});
  const [pickerKey, setPickerKey] = useState(0);
  const [confirmDelete, setConfirmDelete] = useState(false);
  const [dirty, setDirty] = useState(false);
  const isEdit = Boolean(item);
  const recentUndo = useRecentUndo(item?.id ?? '');

  useEffect(() => {
    if (!open) return;
    setErrors({});
    setDirty(false);
    setConfirmDelete(false);
    setPickerKey((k) => k + 1);
    if (item) {
      setDraft({ ingredient: item.ingredient, amount: '', unit: item.unit, expiry: null, threshold: String(item.lowStockThreshold), location: item.storageLocation ?? 'NONE' });
    } else if (presetIngredient) {
      setDraft({ ...EMPTY, ingredient: presetIngredient, unit: presetIngredient.canonicalUnit });
    } else {
      setDraft(EMPTY);
    }
  }, [open, item, presetIngredient]);

  const set = (patch: Partial<Draft>) => {
    setDirty(true);
    setDraft((d) => ({ ...d, ...patch }));
  };

  const validate = (): boolean => {
    const next: typeof errors = {};
    if (!isEdit && !draft.ingredient) next.ingredient = 'Choose an item from the list';
    const amount = Number(draft.amount);
    if (!isEdit && !(amount > 0)) next.amount = 'Enter a quantity above 0';
    if (draft.threshold !== '' && !(Number(draft.threshold) >= 0)) next.threshold = 'Enter 0 or more';
    setErrors(next);
    if (next.ingredient) document.querySelector<HTMLInputElement>('[data-pantry-ingredient] input')?.focus();
    return Object.keys(next).length === 0;
  };

  const save = async (addAnother: boolean) => {
    if (!validate()) return;
    const location = draft.location === 'NONE' ? null : draft.location;
    const threshold = draft.threshold === '' ? undefined : Number(draft.threshold);
    try {
      let saved: PantryItem;
      if (item) {
        saved = await update.mutateAsync({ id: item.id, lowStockThreshold: threshold, storageLocation: location });
        toast.show({ message: 'Saved', tone: 'success' });
      } else {
        const ingredient = draft.ingredient;
        if (!ingredient) return;
        saved = await add.mutateAsync({
          ingredientId: ingredient.id,
          quantity: { amount: Number(draft.amount), unit: draft.unit },
          expiryDate: draft.expiry,
          lowStockThreshold: threshold,
          storageLocation: location,
        });
        toast.show({ message: `Added ${formatQuantity(Number(draft.amount), draft.unit)} ${ingredient.name.toLowerCase()}`, tone: 'success' });
      }
      onSaved?.(saved);
      if (addAnother) {
        setDraft({ ...EMPTY, location: draft.location });
        setDirty(false);
        setPickerKey((k) => k + 1);
        setTimeout(() => document.querySelector<HTMLInputElement>('[data-pantry-ingredient] input')?.focus(), 0);
      } else onOpenChange(false);
    } catch (e) {
      toast.show({ message: errorMessage(e), tone: 'error' });
    }
  };

  const saving = add.isPending || update.isPending;
  const unitOptions = UNIT_OPTIONS.map((u) => ({ value: u.value, label: u.label }));

  return (
    <Sheet
      open={open}
      onOpenChange={onOpenChange}
      title={item ? item.ingredient.name : 'Add to pantry'}
      description={item ? `You have ${formatQuantity(item.totalQuantity, item.unit)}. Use the + and − buttons in the list to change the amount.` : undefined}
      dirty={dirty}
      onSubmit={(e) => {
        e.preventDefault();
        void save(false);
      }}
      footer={
        <div className={styles.sheetFooter}>
          {!isEdit ? (
            <Button type="button" variant="secondary" write disabled={saving} onClick={() => void save(true)}>
              Save and add another
            </Button>
          ) : null}
          <Button type="submit" variant="primary" loading={saving}>
            {isEdit ? 'Save' : 'Add to pantry'}
          </Button>
        </div>
      }
    >
      <div className={styles.form}>
        {!isEdit ? (
          <div data-pantry-ingredient>
            <IngredientPicker
              key={pickerKey}
              label="Item"
              error={errors.ingredient}
              unitForNew={draft.unit}
              initialQuery={draft.ingredient?.name ?? ''}
              onPick={(ing) => set({ ingredient: ing, unit: ing.canonicalUnit, threshold: 'defaultThreshold' in ing && ing.defaultThreshold !== null ? String(ing.defaultThreshold) : draft.threshold })}
            />
          </div>
        ) : null}
        {!isEdit ? (
          <NumberUnitField
            label="Quantity"
            amount={draft.amount}
            onAmountChange={(v) => set({ amount: v })}
            unit={draft.unit}
            onUnitChange={(u) => set({ unit: u as Unit })}
            units={unitOptions}
            error={errors.amount}
          />
        ) : null}
        {!isEdit ? <ExpiryField value={draft.expiry} onChange={(d) => set({ expiry: d })} today={today} /> : null}
        <TextField
          label={`Running low below (${unitLabel(item?.unit ?? draft.unit)})`}
          optional
          type="number"
          inputMode="decimal"
          min={0}
          value={draft.threshold}
          onChange={(e) => set({ threshold: e.target.value })}
          helper="HOMI adds it to the shopping list when stock drops below this."
          error={errors.threshold}
        />
        <SegmentedControl<LocationValue>
          label="Stored in"
          value={draft.location}
          onChange={(v) => set({ location: v })}
          options={[
            { value: 'FRIDGE', label: 'Fridge' },
            { value: 'FREEZER', label: 'Freezer' },
            { value: 'SHELF', label: 'Shelf' },
            { value: 'NONE', label: 'Not set' },
          ]}
        />
        {item ? (
          <div className={styles.dangerActions}>
            <Button
              type="button"
              variant="secondary"
              write
              disabled={item.totalQuantity === 0 || adjust.isPending}
              onClick={() =>
                adjust.mutate(
                  { id: item.id, setToZero: true },
                  {
                    onSuccess: (r) => {
                      showResult(r, `Marked ${item.ingredient.name.toLowerCase()} as used up`, { itemIds: [item.id] });
                      onOpenChange(false);
                    },
                    onError: (e) => toast.show({ message: errorMessage(e), tone: 'error' }),
                  },
                )
              }
            >
              Used it all
            </Button>
            {recentUndo ? (
              <Button type="button" variant="secondary" icon={Undo2} write onClick={recentUndo}>
                Undo last change
              </Button>
            ) : null}
            <Button type="button" variant="dangerGhost" onClick={() => setConfirmDelete(true)}>
              Remove from pantry
            </Button>
          </div>
        ) : null}
        {item && open && !confirmDelete ? <PantryLog itemId={item.id} /> : null}
        {item && confirmDelete ? (
          <div className={styles.inlineConfirm} role="alert">
            <p className="t-body">Remove {item.ingredient.name.toLowerCase()} from the pantry? You can add it again later.</p>
            <div className={styles.sheetFooter}>
              <Button type="button" variant="secondary" onClick={() => setConfirmDelete(false)}>
                Keep it
              </Button>
              <Button
                type="button"
                variant="danger"
                write
                loading={del.isPending}
                onClick={() =>
                  del.mutate(item.id, {
                    onSuccess: () => {
                      toast.show({ message: 'Removed from pantry', tone: 'success' });
                      setConfirmDelete(false);
                      onOpenChange(false);
                    },
                    onError: (e) => toast.show({ message: errorMessage(e), tone: 'error' }),
                  })
                }
              >
                Remove
              </Button>
            </div>
          </div>
        ) : null}
      </div>
    </Sheet>
  );
}
