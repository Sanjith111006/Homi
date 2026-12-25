import { afterEach, describe, expect, it } from 'vitest';
import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { createMemoryRouter, RouterProvider } from 'react-router-dom';
import { AppProviders, queryClient } from '@/app/providers/AppProviders';
import { RequireAuth } from '@/app/guards/guards';
import { tokenStore } from '@/lib/auth/tokenStore';
import { db, setSessionUserId } from '@/test/msw/db';
import { MealPlanPage } from './pages/MealPlanPage';

afterEach(() => {
  setSessionUserId(null);
  tokenStore.set(null);
  queryClient.clear();
});

describe('cancel a planned meal (FR-COOK-09)', () => {
  it('asks first, then removes the meal and its cooking task', async () => {
    setSessionUserId(db.users[0].id);
    const router = createMemoryRouter([{ path: '/', element: <RequireAuth><MealPlanPage /></RequireAuth> }]);
    render(
      <AppProviders>
        <RouterProvider router={router} />
      </AppProviders>,
    );
    const meal = db.mealPlans.find((m) => m.status === 'PLANNED' && m.cookingTaskId);
    if (!meal) throw new Error('No planned meal in the mock data');
    const askToCancel = async () => {
      await userEvent.click(await screen.findByRole('button', { name: `Options for ${meal.recipeName}` }));
      await userEvent.click(await screen.findByRole('menuitem', { name: 'Cancel meal' }));
      return within(await screen.findByRole('alertdialog', { name: `Cancel ${meal.recipeName}?` }));
    };

    await userEvent.click((await askToCancel()).getByRole('button', { name: 'Keep meal' }));
    expect(meal.status).toBe('PLANNED');

    await userEvent.click((await askToCancel()).getByRole('button', { name: 'Cancel meal' }));
    expect(await screen.findByText(`Cancelled ${meal.recipeName.toLowerCase()}`)).toBeInTheDocument();
    expect(db.mealPlans.find((m) => m.id === meal.id)?.status).toBe('CANCELLED');
    expect(db.tasks.some((t) => t.id === meal.cookingTaskId)).toBe(false);
  });
});
