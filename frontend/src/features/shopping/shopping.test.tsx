import { afterEach, describe, expect, it } from 'vitest';
import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { createMemoryRouter, RouterProvider } from 'react-router-dom';
import type { ShoppingItem } from '@/api/contract';
import { AppProviders, queryClient } from '@/app/providers/AppProviders';
import { RequireAuth } from '@/app/guards/guards';
import { tokenStore } from '@/lib/auth/tokenStore';
import { db, setSessionUserId } from '@/test/msw/db';
import { expectNoAxeViolations } from '@/test/ui';
import { RestockSheet } from './components/RestockSheet';

afterEach(() => {
  setSessionUserId(null);
  tokenStore.set(null);
  queryClient.clear();
});

const householdId = () => db.households[0].id;

function handTyped(name: string): ShoppingItem {
  db.shopping.push({ id: `shop-${name}`, householdId: householdId(), ingredientId: null, customName: name, quantity: null, bought: true, sources: [], addedBy: db.users[0].id, createdAt: new Date().toISOString() });
  return { id: `shop-${name}`, ingredient: null, customName: name, quantity: null, category: 'OTHER', bought: true, sources: [], addedBy: null, createdAt: new Date().toISOString() };
}

function renderSheet(items: ShoppingItem[]) {
  setSessionUserId(db.users[0].id);
  const router = createMemoryRouter([{ path: '/', element: <RequireAuth><RestockSheet items={items} open onOpenChange={() => undefined} /></RequireAuth> }]);
  render(
    <AppProviders>
      <RouterProvider router={router} />
    </AppProviders>,
  );
}

describe('restock hand-typed items (S23, ADR 0020)', () => {
  it('only clears them from the list unless the user says otherwise', async () => {
    renderSheet([handTyped('Bin bags')]);
    const sheet = within(await screen.findByRole('dialog'));
    expect(sheet.getByRole('switch', { name: 'Add to pantry (Bin bags)' })).not.toBeChecked();
    expect(sheet.queryByLabelText('Quantity of Bin bags')).not.toBeInTheDocument();
    await userEvent.click(sheet.getByRole('button', { name: 'Clear from list' }));
    await waitFor(() => expect(db.shopping.some((s) => s.customName === 'Bin bags')).toBe(false));
    expect(db.ingredients.some((i) => i.name === 'Bin bags')).toBe(false);
  });

  it('adds one to the pantry with its amount and category', async () => {
    renderSheet([handTyped('Oat biscuits'), handTyped('Bin bags')]);
    const sheet = within(await screen.findByRole('dialog'));
    await userEvent.click(sheet.getByRole('switch', { name: 'Add to pantry (Oat biscuits)' }));
    const amount = sheet.getByLabelText('Quantity of Oat biscuits');
    await userEvent.clear(amount);
    await userEvent.click(sheet.getByRole('button', { name: 'Add to pantry' }));
    expect(sheet.getByText('Enter a quantity above 0')).toBeInTheDocument();
    await expectNoAxeViolations();

    await userEvent.type(amount, '3');
    await userEvent.selectOptions(sheet.getByLabelText('Category of Oat biscuits'), 'SNACKS');
    await userEvent.click(sheet.getByRole('button', { name: 'Add to pantry' }));
    await waitFor(() => expect(db.ingredients.find((i) => i.name === 'Oat biscuits')).toMatchObject({ category: 'SNACKS', isCustom: true }));
    const ingredientId = db.ingredients.find((i) => i.name === 'Oat biscuits')?.id;
    expect(db.pantry.find((p) => p.ingredientId === ingredientId)?.batches).toMatchObject([{ quantity: 3 }]);
    expect(db.ingredients.some((i) => i.name === 'Bin bags')).toBe(false);
  });
});
