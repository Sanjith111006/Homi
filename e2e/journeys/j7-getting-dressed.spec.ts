import path from 'node:path';
import { isoDate, ownerWithHousehold } from '../support/api';
import { expect, expectAccessible, test } from '../support/fixtures';
import { OutfitsPage } from '../pages';

// PRD §7 J7 (FR-WARD-*): with tagged clothes, Outfits suggests combinations for an occasion and "Wear today" logs
// them. Photo upload is covered by the backend tests (Cloudinary is not called from E2E).
test('J7 Getting dressed: pick an occasion, wear a suggested outfit', async ({ page }) => {
  const { api } = await ownerWithHousehold(page.request);
  for (const item of [
    { name: 'Blue kurta', category: 'TOP', colour: 'BLUE' },
    { name: 'White shirt', category: 'TOP', colour: 'WHITE' },
    { name: 'Black jeans', category: 'BOTTOM', colour: 'BLACK' },
    { name: 'Beige chinos', category: 'BOTTOM', colour: 'BEIGE' },
    { name: 'White sneakers', category: 'FOOTWEAR', colour: 'WHITE' },
  ]) await api.addClothing({ ...item, occasions: ['COLLEGE_OFFICE', 'CASUAL'] });

  const outfits = await new OutfitsPage(page).open();
  await outfits.ask('party tomorrow');
  await expect(page.getByRole('radio', { name: 'Party' })).toBeChecked();
  await outfits.occasion('College or office');
  await page.getByLabel('Day').selectOption({ label: 'Today' });
  await expect(outfits.ideas.first().getByRole('list', { name: 'Pros' })).toBeVisible();
  await expect(outfits.ideas.first().getByRole('list', { name: 'Cons' })).toBeVisible();
  expect(await outfits.ideas.count()).toBeLessThanOrEqual(3);
  await expectAccessible(page, 'S26 Outfit suggestions');

  const first = outfits.ideas.first();
  const picture = (await outfits.outfitPicture(first).getAttribute('aria-label')) ?? '';
  await first.getByRole('button', { name: 'Wear today' }).click();
  // Step 5 (rule R10): HOMI offers an "Iron outfit" task for this evening.
  await outfits.expectToast('Add a task to iron your outfit this evening?');
  await page.getByRole('button', { name: 'Add task' }).filter({ visible: true }).click();
  await outfits.expectToast('Task added');
  const tasks = await api.get<{ title: string }[]>(`/tasks?date=${isoDate(0)}`);
  expect(tasks.map((t) => t.title)).toContain('Iron outfit');

  // Worn today: those clothes show "Worn today" in the wardrobe.
  const worn = picture.replace(/^Outfit: /, '').split(', ');
  await page.goto('/wardrobe');
  for (const name of worn) await expect(page.getByRole('button', { name: new RegExp(`${name}.*Worn today`, 'i') })).toBeVisible();
});

// J7 step 1 (ADR 0032): a photo and the category are enough; HOMI tags the rest. Locally the backend has no vision key,
// so the tags come from the pixels, and photos are stored on disk under /dev-images/ (Cloudinary in the deployed app).
test('J7 Getting dressed: add clothing with only a photo and a category', async ({ page }) => {
  await ownerWithHousehold(page.request);
  await page.goto('/wardrobe');
  await page.getByRole('button', { name: 'Add clothing' }).filter({ visible: true }).first().click();
  const sheet = page.getByRole('dialog');
  await expect(sheet.getByRole('heading', { name: 'Add clothing' })).toBeVisible();

  const chooser = page.waitForEvent('filechooser');
  await sheet.getByRole('button', { name: 'Choose photos' }).click();
  await (await chooser).setFiles(path.resolve('../frontend/public/icons/icon-512.png'));
  await expect(sheet.getByRole('img', { name: 'Photo 1' })).toBeVisible();
  await sheet.getByRole('group', { name: 'Category' }).getByRole('button', { name: 'Top' }).click();
  await sheet.getByRole('button', { name: 'Kurta', exact: true }).click();
  await expectAccessible(page, 'S25 Add clothing');
  await sheet.getByRole('button', { name: 'Add item' }).click();
  await expect(sheet.getByRole('heading', { name: 'Added to your wardrobe' })).toBeVisible();
  await expect(sheet.getByText('Best guess')).toBeVisible();

  // The guess can be corrected; saving it means the tags are right.
  await sheet.getByRole('button', { name: /^Edit / }).click();
  await sheet.getByLabel('Name').fill('Blue kurta');
  await sheet.getByRole('button', { name: 'Save changes' }).click();
  await sheet.getByRole('button', { name: 'Done' }).click();
  await expect(sheet).toBeHidden();

  // The tile shows the uploaded photo, loaded from the server (not the category icon).
  const tile = page.getByRole('button', { name: /Blue kurta/ });
  await expect(tile).toBeVisible();
  await expect(tile.getByText('Check tags')).toBeHidden();
  const photo = tile.locator('img');
  await expect(photo).toHaveAttribute('src', /\/(dev-images|res\.cloudinary\.com)\//);
  await expect.poll(() => photo.evaluate((img: HTMLImageElement) => img.complete && img.naturalWidth > 0)).toBe(true);
});
