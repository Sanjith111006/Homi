import { isoDate, ownerWithHousehold } from '../support/api';
import { expect, expectAccessible, test } from '../support/fixtures';
import { MyDayPage, RecipeDetailPage, RecipesPage, ShoppingPage, TaskDetailPage } from '../pages';

// PRD §7 J2 (FR-REC-*, rules R2, R3, R5): plan a meal, the missing ingredient goes to the shopping list, a
// cooking task appears, and finishing it deducts what was used from the pantry.
test('J2 What can I cook tonight: plan, cook, and the pantry updates', async ({ page }) => {
  const { api } = await ownerWithHousehold(page.request);
  // Jeera Rice needs basmati rice and cumin (essential), bay leaf, and salt, oil and water, which this household
  // keeps as staples (always in stock, FR-REC-05). Bay leaf is the one thing missing.
  const staples = await Promise.all(['Salt', 'Cooking oil', 'Water'].map((n) => api.ingredient(n)));
  await api.put('/household/pantry-staples', { ingredientIds: staples.map((i) => i.id) });
  await api.addPantryStock('Basmati rice', 1000);
  await api.addPantryStock('Cumin seeds', 100);

  const recipes = await new RecipesPage(page).open();
  await recipes.meal('Dinner');
  await recipes.search('Jeera Rice');
  await expect(recipes.card('Jeera Rice')).toBeVisible();
  await expectAccessible(page, 'S16 Recipes');
  await recipes.card('Jeera Rice').click();

  const detail = new RecipeDetailPage(page);
  await expect(detail.heading('Jeera Rice')).toBeVisible();
  await expectAccessible(page, 'S17 Recipe detail');
  await detail.cookThis('Jeera Rice', 'Tomorrow', '20:00');
  await detail.expectToast('Jeera Rice planned for tomorrow');

  // R2: what is missing goes on the shopping list, tagged with the recipe.
  const shopping = await new ShoppingPage(page).open();
  await expect(shopping.item('Bay leaf')).toBeVisible();
  await expect(page.getByText(/Jeera Rice/).first()).toBeVisible();

  // R3: a "Cook Jeera Rice" task at 8:00 PM tomorrow.
  const myDay = await new MyDayPage(page).open();
  await myDay.selectDate(isoDate(1));
  await expect(myDay.taskLink('Cook Jeera Rice')).toBeVisible();
  await expect(page.getByRole('checkbox', { name: /^Cook Jeera Rice, due .*8:00 PM/ })).toBeVisible();
  await myDay.taskLink('Cook Jeera Rice').click();

  // Finishing the cooking task asks to update the pantry (R5), prefilled with the amounts to deduct.
  const task = new TaskDetailPage(page);
  await task.visibleButton('Mark as done').click();
  await expect(task.dialog.getByRole('heading', { name: 'Update pantry?' })).toBeVisible();
  await expect(task.dialog.getByRole('list', { name: 'Ingredients to deduct' }).getByText('Basmati rice')).toBeVisible();
  await expectAccessible(page, 'S19 Cooked confirmation');
  await task.dialog.getByRole('button', { name: 'Update pantry' }).click();
  await task.expectToast('Pantry updated');

  const rice = await api.get<{ items: { ingredient: { name: string }; totalQuantity: number }[] }>('/pantry-items?q=Basmati');
  expect(rice.items.find((i) => i.ingredient.name === 'Basmati rice')?.totalQuantity).toBe(750);
});
