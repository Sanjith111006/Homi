import { afterEach, describe, expect, it } from 'vitest';
import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { createMemoryRouter, RouterProvider } from 'react-router-dom';
import { AppProviders, queryClient } from '@/app/providers/AppProviders';
import { PublicOnly, RequireAuth } from '@/app/guards/guards';
import { LoginPage } from '@/features/auth/pages/LoginPage';
import { tokenStore } from '@/lib/auth/tokenStore';
import { db, setSessionUserId, type UserRec } from '@/test/msw/db';
import { SettingsPage } from './pages/SettingsPage';

afterEach(() => {
  setSessionUserId(null);
  tokenStore.set(null);
  queryClient.clear();
});

function renderSettings(user: UserRec) {
  setSessionUserId(user.id);
  const router = createMemoryRouter(
    [
      { path: '/settings', element: <RequireAuth><SettingsPage /></RequireAuth> },
      { path: '/login', element: <PublicOnly><LoginPage /></PublicOnly> },
    ],
    { initialEntries: ['/settings'] },
  );
  render(
    <AppProviders>
      <RouterProvider router={router} />
    </AppProviders>,
  );
  return router;
}

function userWithRole(role: 'OWNER' | 'MEMBER'): UserRec {
  const user = db.users.find((u) => u.role === role);
  if (!user) throw new Error(`No ${role} in the mock data`);
  return user;
}

describe('delete account (DR-03, ADR 0013)', () => {
  it('needs the right password, then lands on a plain login page', async () => {
    const user = userWithRole('MEMBER');
    const router = renderSettings(user);
    await userEvent.click(await screen.findByRole('button', { name: 'Delete account' }));
    const dialog = within(await screen.findByRole('alertdialog'));
    const confirm = dialog.getByRole('button', { name: 'Delete account' });
    expect(confirm).toBeDisabled();

    await userEvent.type(dialog.getByLabelText('Your password'), 'wrong-pass1');
    await userEvent.click(confirm);
    expect(await dialog.findByText("That password isn't right")).toBeInTheDocument();
    expect(db.users).toContainEqual(expect.objectContaining({ id: user.id }));

    await userEvent.clear(dialog.getByLabelText('Your password'));
    await userEvent.type(dialog.getByLabelText('Your password'), user.password);
    await userEvent.click(confirm);
    expect(await screen.findByRole('heading', { name: 'Welcome back' })).toBeInTheDocument();
    expect(screen.getByText('Your account was deleted')).toBeInTheDocument();
    expect(screen.queryByText(/session expired/i)).not.toBeInTheDocument();
    expect(router.state.location.search).toBe('');
    expect(db.users.some((u) => u.id === user.id)).toBe(false);
  });

  it('sends an owner with other members to Household first', async () => {
    renderSettings(userWithRole('OWNER'));
    expect(await screen.findByText(/Make another member the owner before you delete your account/)).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Go to Household' })).toHaveAttribute('href', '/household');
    expect(screen.queryByRole('button', { name: 'Delete account' })).not.toBeInTheDocument();
  });

  it('warns a sole owner that the household goes too', async () => {
    const user = userWithRole('OWNER');
    db.users.forEach((u) => {
      if (u.id !== user.id) u.householdId = null;
    });
    renderSettings(user);
    await userEvent.click(await screen.findByRole('button', { name: 'Delete account' }));
    expect(await screen.findByText(/You're the only member, so .* is deleted too/)).toBeInTheDocument();
  });
});
