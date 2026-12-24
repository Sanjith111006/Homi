import { afterEach, describe, expect, it } from 'vitest';
import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { createMemoryRouter, RouterProvider } from 'react-router-dom';
import { AppProviders, queryClient } from '@/app/providers/AppProviders';
import { RequireAuth } from '@/app/guards/guards';
import { db, setSessionUserId } from '@/test/msw/db';
import { MyDayPage } from './pages/MyDayPage';

afterEach(() => {
  setSessionUserId(null);
  queryClient.clear();
});

describe('My Day ticks (DESIGN §11.3)', () => {
  it('keeps the row for a moment, offers Undo, and restores the task', async () => {
    setSessionUserId(db.users[0].id);
    const task = db.tasks.find((t) => t.userId === db.users[0].id && t.status === 'PENDING' && !t.dueTime && t.steps.length === 0 && !t.mealPlanId);
    if (!task) throw new Error('The seed needs a plain anytime task');
    const router = createMemoryRouter([{ path: '/my-day', element: <RequireAuth><MyDayPage /></RequireAuth> }], { initialEntries: ['/my-day'] });
    render(
      <AppProviders>
        <RouterProvider router={router} />
      </AppProviders>,
    );
    const tick = await screen.findByRole('checkbox', { name: new RegExp(task.title) });
    await userEvent.click(tick);
    const toast = (await screen.findByText('Marked done')).closest('[role="status"]') ?? document.body;
    // Still visible in its group, although Completed is collapsed.
    expect(screen.getByRole('checkbox', { name: new RegExp(task.title) })).toBeChecked();
    await userEvent.click(within(toast as HTMLElement).getByRole('button', { name: 'Undo' }));
    await waitFor(() => expect(db.tasks.find((t) => t.id === task.id)?.status).toBe('PENDING'));
    await waitFor(() => expect(screen.getByRole('checkbox', { name: new RegExp(task.title) })).not.toBeChecked());
  });
});
