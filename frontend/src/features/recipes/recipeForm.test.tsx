import { afterEach, beforeAll, describe, expect, it } from 'vitest';
import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { createMemoryRouter, RouterProvider } from 'react-router-dom';
import { AppProviders, queryClient } from '@/app/providers/AppProviders';
import { RequireAuth } from '@/app/guards/guards';
import { tokenStore } from '@/lib/auth/tokenStore';
import { db, setSessionUserId, type RecipeRec } from '@/test/msw/db';
import { server } from '@/test/msw/server';
import { expectNoAxeViolations } from '@/test/ui';
import { RecipeFormPage } from './pages/RecipeFormPage';

beforeAll(() => {
  // jsdom has no object URLs.
  URL.createObjectURL = () => 'blob:preview';
  URL.revokeObjectURL = () => undefined;
});

afterEach(() => {
  setSessionUserId(null);
  tokenStore.set(null);
  queryClient.clear();
  db.recipes = db.recipes.filter((r) => r.householdId === null);
});

const photo = (type = 'image/png') => new File(['photo'], 'dinner.png', { type });
const galleryInput = () => {
  const input = document.querySelector<HTMLInputElement>('input[accept="image/jpeg,image/png,image/webp"]');
  if (!input) throw new Error('No photo input');
  return input;
};

function customRecipe(patch: Partial<RecipeRec> = {}): RecipeRec {
  const base = db.recipes[0];
  const r: RecipeRec = { ...base, id: 'rec-custom', householdId: db.households[0].id, name: 'Family khichdi', createdBy: db.users[0].id, version: 1, ...patch };
  db.recipes.push(r);
  return r;
}

function renderForm(path: string) {
  setSessionUserId(db.users[0].id);
  const router = createMemoryRouter(
    [
      { path: '/kitchen/recipes/new', element: <RequireAuth><RecipeFormPage /></RequireAuth> },
      { path: '/kitchen/recipes/:id/edit', element: <RequireAuth><RecipeFormPage /></RequireAuth> },
      { path: '/kitchen/recipes/:id', element: <p>Recipe page</p> },
    ],
    { initialEntries: [path] },
  );
  render(
    <AppProviders>
      <RouterProvider router={router} />
    </AppProviders>,
  );
}

describe('custom recipe photo (S21, US-44)', () => {
  it('uploads the photo after the recipe is saved', async () => {
    customRecipe();
    // jsdom cannot send a real multipart body; e2e/journeys/custom-recipe.spec.ts uploads a real photo.
    const uploads: string[] = [];
    server.use(
      http.put('/api/v1/recipes/:id/photo', ({ params }) => {
        uploads.push(String(params.id));
        return HttpResponse.json({ warnings: [] });
      }),
    );
    renderForm('/kitchen/recipes/rec-custom/edit');
    const section = within(await screen.findByRole('region', { name: 'Photo' }));
    await userEvent.upload(galleryInput(), photo());
    expect(section.getByRole('img', { name: 'Selected recipe photo' })).toHaveAttribute('src', 'blob:preview');
    await expectNoAxeViolations();

    await userEvent.click(screen.getByRole('button', { name: 'Save recipe' }));
    expect(await screen.findByText('Recipe page')).toBeInTheDocument();
    expect(screen.getByText('Recipe saved')).toBeInTheDocument();
    expect(uploads).toEqual(['rec-custom']);
  });

  it('refuses a file of another type before uploading', async () => {
    customRecipe();
    renderForm('/kitchen/recipes/rec-custom/edit');
    await screen.findByRole('region', { name: 'Photo' });
    await userEvent.upload(galleryInput(), photo('image/gif'), { applyAccept: false });
    expect(screen.getByText('Photos must be JPG, PNG or WEBP under 5 MB.')).toBeInTheDocument();
    expect(screen.queryByRole('img', { name: 'Selected recipe photo' })).not.toBeInTheDocument();
  });

  it('keeps the recipe and says so when the photo store is down', async () => {
    const recipe = customRecipe();
    server.use(http.put('/api/v1/recipes/:id/photo', () => HttpResponse.json({ warnings: [{ code: 'IMAGE_UPLOAD_FAILED', message: 'x' }] })));
    renderForm('/kitchen/recipes/rec-custom/edit');
    const name = await screen.findByLabelText('Recipe name');
    await userEvent.clear(name);
    await userEvent.type(name, 'Sunday khichdi');
    await userEvent.upload(galleryInput(), photo());
    await userEvent.click(screen.getByRole('button', { name: 'Save recipe' }));
    expect(await screen.findByText("Recipe saved. Couldn't upload the photo. You can save the recipe without one and add it later.")).toBeInTheDocument();
    expect(recipe.name).toBe('Sunday khichdi');
  });

  it('removes a saved photo', async () => {
    const recipe = customRecipe({ imageUrl: 'data:image/png;base64,AAAA' });
    renderForm('/kitchen/recipes/rec-custom/edit');
    await userEvent.click(await screen.findByRole('button', { name: 'Remove photo' }));
    expect(recipe.imageUrl).not.toBeNull();
    await userEvent.click(screen.getByRole('button', { name: 'Save recipe' }));
    await waitFor(() => expect(recipe.imageUrl).toBeNull());
  });
});

describe('editing a recipe someone else changed (API.md §14.3)', () => {
  it('loads the latest version, so the next save works', async () => {
    const recipe = customRecipe();
    renderForm('/kitchen/recipes/rec-custom/edit');
    const name = await screen.findByLabelText('Recipe name');
    recipe.name = 'Khichdi by Ravi';
    recipe.version = 2;

    await userEvent.type(name, ' for four');
    await userEvent.click(screen.getByRole('button', { name: 'Save recipe' }));
    expect(await screen.findByText(/Someone else changed this/)).toBeInTheDocument();
    await waitFor(() => expect(screen.getByLabelText('Recipe name')).toHaveValue('Khichdi by Ravi'));

    await userEvent.type(screen.getByLabelText('Recipe name'), ' for four');
    await userEvent.click(screen.getByRole('button', { name: 'Save recipe' }));
    expect(await screen.findByText('Recipe page')).toBeInTheDocument();
    expect(recipe).toMatchObject({ name: 'Khichdi by Ravi for four', version: 3 });
  });

  it('keeps unsaved edits when the pantry changes in the background', async () => {
    customRecipe();
    renderForm('/kitchen/recipes/rec-custom/edit');
    await userEvent.type(await screen.findByLabelText('Recipe name'), ' for four');
    const stock = db.pantry.find((p) => p.ingredientId === db.recipes[0].ingredients[0].ingredientId);
    db.pantry = db.pantry.filter((p) => p !== stock);
    await queryClient.refetchQueries();
    expect(screen.getByLabelText('Recipe name')).toHaveValue('Family khichdi for four');
    if (stock) db.pantry.push(stock);
  });
});

it('says when an ingredient is listed twice', async () => {
  const twice = db.recipes[0].ingredients[0];
  customRecipe({ ingredients: [twice, twice] });
  renderForm('/kitchen/recipes/rec-custom/edit');
  await screen.findByLabelText('Recipe name');
  await userEvent.click(screen.getByRole('button', { name: 'Save recipe' }));
  expect(await screen.findByText('This ingredient is already in the list')).toBeInTheDocument();
});
