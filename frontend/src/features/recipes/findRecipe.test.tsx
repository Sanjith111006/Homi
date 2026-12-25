import { afterEach, describe, expect, it } from 'vitest';
import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { createMemoryRouter, RouterProvider } from 'react-router-dom';
import { AppProviders, queryClient } from '@/app/providers/AppProviders';
import { RequireAuth } from '@/app/guards/guards';
import { tokenStore } from '@/lib/auth/tokenStore';
import { clearSessionState } from '@/lib/hooks/useSessionState';
import { db, setSessionUserId, totalOf, type RecipeRec } from '@/test/msw/db';
import { server } from '@/test/msw/server';
import { expectNoAxeViolations } from '@/test/ui';
import { CookedConfirmationSheet } from './components/CookedConfirmationSheet';
import { FindRecipePage } from './pages/FindRecipePage';
import { RecipeDetailPage } from './pages/RecipeDetailPage';

const household = db.households[0];

afterEach(() => {
  setSessionUserId(null);
  tokenStore.set(null);
  queryClient.clear();
  clearSessionState();
  db.recipes = db.recipes.filter((r) => r.householdId === null);
  db.ingredients = db.ingredients.filter((i) => i.householdId === null);
});

/** Counts requests to the AI endpoint without changing its answer. */
function countRequests(): { bodies: unknown[] } {
  const seen = { bodies: [] as unknown[] };
  server.events.on('request:start', ({ request }) => {
    if (request.url.endsWith('/recipes/ideas')) void request.clone().json().then((b) => seen.bodies.push(b));
  });
  return seen;
}

function ownRecipe(name: string) {
  const r: RecipeRec = { ...db.recipes[0], id: `rec-${name}`, householdId: household.id, name, createdBy: db.users[0].id, version: 1, mealTypes: ['BREAKFAST', 'LUNCH', 'DINNER', 'SNACK'] };
  db.recipes.push(r);
}

function renderPage() {
  setSessionUserId(db.users[0].id);
  const router = createMemoryRouter(
    [
      { path: '/kitchen/recipes/find', element: <RequireAuth><FindRecipePage /></RequireAuth> },
      { path: '/kitchen/recipes/:id', element: <RequireAuth><RecipeDetailPage /></RequireAuth> },
    ],
    { initialEntries: ['/kitchen/recipes/find'] },
  );
  render(
    <AppProviders>
      <RouterProvider router={router} />
    </AppProviders>,
  );
  return router;
}

const pickDinner = async () => userEvent.click(await screen.findByRole('radio', { name: 'Dinner' }));
const ideas = () => screen.findByRole('list', { name: 'Ideas from HOMI' });

describe('Find a recipe (ADR 0032)', () => {
  it('suggests new recipes by itself when the household has none of its own', async () => {
    const seen = countRequests();
    renderPage();

    expect(within(await ideas()).getAllByRole('listitem').length).toBeGreaterThan(0);
    expect(await screen.findByRole('heading', { name: 'From the recipe book' })).toBeInTheDocument();
    await waitFor(() => expect(seen.bodies).toHaveLength(1));
    await expectNoAxeViolations();
  });

  it('shows the household’s own recipes first and only asks for ideas on request', async () => {
    ownRecipe('Family khichdi');
    const seen = countRequests();
    renderPage();
    await pickDinner();

    expect(await screen.findByRole('link', { name: /Family khichdi/ })).toBeInTheDocument();
    expect(seen.bodies).toHaveLength(0);
    expect(screen.queryByRole('list', { name: 'Ideas from HOMI' })).not.toBeInTheDocument();

    await userEvent.type(screen.getByRole('searchbox', { name: 'What do you feel like?' }), 'something light{Enter}');
    const first = within(await ideas()).getAllByRole('listitem').length;
    expect(seen.bodies[0]).toMatchObject({ mealType: 'DINNER', wish: 'something light', exclude: [] });

    await userEvent.click(await screen.findByRole('button', { name: 'Suggest more' }));
    await waitFor(async () => expect(within(await ideas()).getAllByRole('listitem').length).toBeGreaterThan(first));
    expect((seen.bodies[1] as { exclude: string[] }).exclude).toHaveLength(first);
  });

  it('saves an idea with an ingredient that is new to the household, then opens planning', async () => {
    ownRecipe('Family khichdi');
    const router = renderPage();
    await pickDinner();
    await userEvent.click(await screen.findByRole('button', { name: 'Suggest dinner ideas' }));

    await userEvent.click(await screen.findByRole('button', { name: /^Coconut lemongrass vegetable curry/ }));
    const sheet = within(await screen.findByRole('dialog', { name: 'Coconut lemongrass vegetable curry' }));
    expect(sheet.getByText('Lemongrass')).toBeInTheDocument();
    expect(db.recipes.some((r) => r.name === 'Coconut lemongrass vegetable curry')).toBe(false);
    await userEvent.click(sheet.getByRole('button', { name: 'Save and plan' }));

    expect(await screen.findByRole('dialog', { name: 'Cook Coconut lemongrass vegetable curry' })).toBeInTheDocument();
    const saved = db.recipes.find((r) => r.name === 'Coconut lemongrass vegetable curry');
    expect(saved?.householdId).toBe(household.id);
    expect(saved?.ingredients).toHaveLength(4);
    expect(db.ingredients.find((i) => i.name === 'Lemongrass')).toMatchObject({ householdId: household.id, canonicalUnit: 'PCS' });
    expect(router.state.location.pathname).toBe(`/kitchen/recipes/${saved?.id}`);
  });

  it('keeps the recipe book usable when AI is not set up', async () => {
    server.use(http.post('/api/v1/recipes/ideas', () => HttpResponse.json({ status: 503, code: 'SERVICE_UNAVAILABLE', detail: '', requestId: 'r' }, { status: 503 })));
    renderPage();

    expect(await screen.findByText(/HOMI can't suggest new recipes right now/)).toBeInTheDocument();
    expect(await screen.findByRole('heading', { name: 'From the recipe book' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Try again' })).toBeEnabled();
  });
});

describe('using up an ingredient (R1)', () => {
  it('says it goes on the shopping list, and adds it even if it was already low', async () => {
    const meal = db.mealPlans.find((m) => m.status === 'PLANNED' && m.recipeId);
    const recipe = db.recipes.find((r) => r.id === meal?.recipeId);
    const pantry = db.pantry.find((p) => p.householdId === household.id && recipe?.ingredients.some((i) => i.ingredientId === p.ingredientId && i.unit === p.unit) && !household.staples.includes(p.ingredientId));
    const line = recipe?.ingredients.find((i) => i.ingredientId === pantry?.ingredientId);
    if (!meal || !recipe || !pantry || !line) throw new Error('No planned meal that uses the pantry in the mock data');
    const ingredientName = db.ingredients.find((i) => i.id === pantry.ingredientId)?.name ?? '';
    const needed = (line.quantity * meal.servings) / recipe.servings;
    pantry.batches = [{ id: 'last-bit', quantity: needed, expiryDate: null, kept: false }];
    pantry.threshold = needed * 2;
    db.shopping = db.shopping.filter((s) => s.ingredientId !== pantry.ingredientId);
    setSessionUserId(db.users[0].id);
    const router = createMemoryRouter([{ path: '/', element: <RequireAuth><CookedConfirmationSheet mealPlanId={meal.id} onClose={() => undefined} /></RequireAuth> }]);
    render(
      <AppProviders>
        <RouterProvider router={router} />
      </AppProviders>,
    );

    const row = (await screen.findByText(ingredientName)).parentElement as HTMLElement;
    expect(await within(row).findByText('Used up. HOMI adds it to your Shopping list.')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Update pantry' }));

    await waitFor(() => expect(totalOf(pantry)).toBe(0));
    expect(db.shopping.some((s) => s.ingredientId === pantry.ingredientId)).toBe(true);
  });
});
