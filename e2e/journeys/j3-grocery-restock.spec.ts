import { ownerWithHousehold } from '../support/api';
import { expect, expectAccessible, test } from '../support/fixtures';
import { ShoppingPage } from '../pages';

// PRD §7 J3 (FR-SHOP-*, rule R9): tick what was bought, then Done shopping restocks the pantry.
test('J3 Grocery restock: bought items move into the pantry', async ({ page }) => {
  const { api } = await ownerWithHousehold(page.request);
  const milk = await api.ingredient('Milk');
  await api.post('/shopping-items', { ingredientId: milk.id, quantity: { amount: 1000, unit: milk.canonicalUnit } });

  const shopping = await new ShoppingPage(page).open();
  await shopping.addCustom('Dish soap');
  await expect(shopping.item('Milk')).toBeVisible();
  await expectAccessible(page, 'S22 Shopping list');

  await shopping.tick('Milk');
  await shopping.tick('Dish soap');
  await expect(shopping.section('In basket')).toContainText('Milk');

  await shopping.doneShopping({ Milk: '2' });
  await shopping.expectToast('Shopping done');
  await expect(shopping.item('Milk')).toBeHidden();
  await expect(shopping.item('Dish soap')).toBeHidden();

  // Milk is now in the pantry; the free-text item was only cleared from the list.
  await page.goto('/kitchen/pantry');
  await expect(page.getByRole('link', { name: /^Milk/ }).or(page.getByRole('button', { name: /^Milk/ })).first()).toBeVisible();
  const pantry = await api.get<{ items: { ingredient: { name: string }; totalQuantity: number }[] }>('/pantry-items?q=Milk');
  expect(pantry.items.find((i) => i.ingredient.name === 'Milk')?.totalQuantity).toBeGreaterThan(0);
});
