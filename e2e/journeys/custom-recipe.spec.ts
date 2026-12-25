import path from 'node:path';
import { RecipeFormPage } from '../pages';
import { ownerWithHousehold } from '../support/api';
import { expect, expectAccessible, test } from '../support/fixtures';

const PHOTO = path.resolve('../frontend/public/icons/icon-512.png');

interface SavedRecipe {
  id: string;
  name: string;
  description: string | null;
  imageUrl: string | null;
  version: number;
}

// PRD US-44, FR-COOK-01 and DESIGN §15.5 S21. Locally the backend stores photos on disk and serves them under
// /dev-images/ (Cloudinary in the deployed app).
test('Custom recipe: add one with a photo, then remove the photo and the description', async ({ page }) => {
  const { api } = await ownerWithHousehold(page.request);
  const form = await new RecipeFormPage(page).openNew();
  await form.fillBasics({ name: 'Family khichdi', description: 'Our rainy day dinner' });
  await form.ingredient(1, 'Rice', '200');
  await form.step(1, 'Cook the rice until soft.');
  await form.choosePhoto(PHOTO);
  await expectAccessible(page, 'S21 Custom recipe form with a photo');
  await form.save('Add recipe');

  await expect(form.heading('Family khichdi')).toBeVisible();
  await expect(page.getByRole('region', { name: 'Steps' }).getByRole('list')).toHaveCSS('list-style-type', 'decimal');
  const photo = page.locator('main img').first();
  await expect(photo).toHaveAttribute('src', /\/(dev-images|res\.cloudinary\.com)\//);
  await expect.poll(() => photo.evaluate((img: HTMLImageElement) => img.complete && img.naturalWidth > 0)).toBe(true);

  const id = new URL(page.url()).pathname.split('/').pop()!;
  await form.openEdit(id);
  await page.getByRole('button', { name: 'Remove photo' }).click();
  await form.description.fill('');
  await form.save('Save recipe');
  await expect(form.heading('Family khichdi')).toBeVisible();
  expect(await api.get<SavedRecipe>(`/recipes/${id}`)).toMatchObject({ imageUrl: null, description: null });
});

// API.md §14.3: a conflicting edit loads the latest version, and the next save works.
test('Editing a recipe someone else just changed loads their version first', async ({ page }) => {
  const { api } = await ownerWithHousehold(page.request);
  const rice = await api.ingredient('Rice');
  const recipe = await api.post<SavedRecipe>('/recipes', {
    name: 'Family khichdi', cuisine: 'INDIAN', diet: 'VEGETARIAN', mealTypes: ['DINNER'], prepMinutes: 30, difficulty: 'EASY', servings: 2,
    steps: ['Cook the rice until soft.'], ingredients: [{ ingredientId: rice.id, quantity: 200, unit: rice.canonicalUnit, isEssential: true }],
  });
  const form = await new RecipeFormPage(page).openEdit(recipe.id);
  await api.patch(`/recipes/${recipe.id}`, { version: recipe.version, name: 'Khichdi by Ravi' });

  await form.name.fill('Khichdi by Asha');
  await form.save('Save recipe');
  await form.expectToast(/Someone else changed this/);
  await expect(form.name).toHaveValue('Khichdi by Ravi');

  await form.name.fill('Khichdi by both');
  await form.save('Save recipe');
  await expect(form.heading('Khichdi by both')).toBeVisible();
});
