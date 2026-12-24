import { useEffect, useRef, useState } from 'react';
import type { ShoppingItem, Unit } from '@/api/contract';
import { Button, NumberUnitField, Sheet, useToast } from '@/design-system';
import { errorMessage } from '@/lib/errors/messages';
import { UNIT_OPTIONS } from '@/lib/format/quantity';
import { useUpdateShoppingItem } from '../api/queries';

/** The optional quantity of a shopping item (US-50). Adding stays one step; this sets or changes how much to buy. */
export function ShoppingQuantitySheet({ item, onClose }: { item: ShoppingItem | null; onClose: () => void }) {
  const toast = useToast();
  const update = useUpdateShoppingItem();
  const [amount, setAmount] = useState('');
  const [unit, setUnit] = useState<Unit>('PCS');
  const [error, setError] = useState<string>();
  const openFor = useRef<string | null>(null);
  // Keeps the title while the sheet closes.
  const name = item?.ingredient?.name ?? item?.customName ?? '';

  useEffect(() => {
    const id = item?.id ?? null;
    if (id === openFor.current) return;
    openFor.current = id;
    if (!item) return;
    setAmount(item.quantity ? String(item.quantity.amount) : '');
    setUnit(item.quantity?.unit ?? item.ingredient?.canonicalUnit ?? 'PCS');
    setError(undefined);
  }, [item]);

  const save = () => {
    if (!item) return;
    if (!(Number(amount) > 0)) return setError('Enter a quantity above 0');
    update.mutate(
      { id: item.id, quantity: { amount: Number(amount), unit } },
      {
        onSuccess: () => {
          toast.show({ message: 'Quantity saved', tone: 'success' });
          onClose();
        },
        onError: (e) => toast.show({ message: errorMessage(e), tone: 'error' }),
      },
    );
  };

  return (
    <Sheet
      open={Boolean(item)}
      onOpenChange={(o) => !o && onClose()}
      title={name}
      description="How much do you need?"
      onSubmit={(e) => {
        e.preventDefault();
        save();
      }}
      footer={
        <Button type="submit" variant="primary" fullWidth loading={update.isPending}>
          Save quantity
        </Button>
      }
    >
      <NumberUnitField
        label="Quantity"
        amount={amount}
        onAmountChange={(v) => {
          setAmount(v);
          setError(undefined);
        }}
        unit={unit}
        onUnitChange={(u) => setUnit(u as Unit)}
        units={UNIT_OPTIONS}
        error={error}
      />
    </Sheet>
  );
}
