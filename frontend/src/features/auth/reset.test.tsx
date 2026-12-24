import { afterEach, describe, expect, it } from 'vitest';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { createMemoryRouter, RouterProvider } from 'react-router-dom';
import { AppProviders, queryClient } from '@/app/providers/AppProviders';
import { PublicOnly } from '@/app/guards/guards';
import { tokenStore } from '@/lib/auth/tokenStore';
import { db, getSessionUserId, setSessionUserId } from '@/test/msw/db';
import { server } from '@/test/msw/server';
import { expectNoAxeViolations } from '@/test/ui';
import { ForgotPasswordPage } from './pages/ForgotPasswordPage';
import { LoginPage } from './pages/LoginPage';
import { ResetPasswordPage } from './pages/ResetPasswordPage';

afterEach(() => {
  setSessionUserId(null);
  tokenStore.set(null);
  queryClient.clear();
});

function renderAt(path: string) {
  const router = createMemoryRouter(
    [
      { path: '/login', element: <PublicOnly><LoginPage /></PublicOnly> },
      { path: '/forgot-password', element: <ForgotPasswordPage /> },
      { path: '/reset-password', element: <ResetPasswordPage /> },
      { path: '/home', element: <h1>Home screen</h1> },
    ],
    { initialEntries: [path] },
  );
  render(
    <AppProviders>
      <RouterProvider router={router} />
    </AppProviders>,
  );
  return router;
}

describe('forgot password (US-06)', () => {
  it('carries the typed email over from login without putting it in the URL', async () => {
    const router = renderAt('/login');
    await userEvent.type(await screen.findByLabelText('Email'), 'asha@example.com');
    await userEvent.click(screen.getByRole('link', { name: 'Forgot password?' }));
    expect(await screen.findByRole('heading', { name: 'Forgot your password?' })).toBeInTheDocument();
    expect(screen.getByLabelText('Email')).toHaveValue('asha@example.com');
    expect(router.state.location.search).toBe('');
    await expectNoAxeViolations();
  });

  it.each(['asha@example.com', 'nobody@example.com'])('says the same thing for %s, whether or not it has an account', async (email) => {
    renderAt('/forgot-password');
    await userEvent.type(await screen.findByLabelText('Email'), email);
    await userEvent.click(screen.getByRole('button', { name: 'Send reset link' }));
    expect(await screen.findByRole('heading', { name: 'Check your email' })).toBeInTheDocument();
    const message = screen.getByText(/has a HOMI account/);
    expect(message).toHaveTextContent(`If ${email} has a HOMI account, we've sent it a link`);
    expect(message).toHaveFocus();
  });

  it('checks the email format and shows server problems', async () => {
    renderAt('/forgot-password');
    await userEvent.type(await screen.findByLabelText('Email'), 'asha');
    await userEvent.click(screen.getByRole('button', { name: 'Send reset link' }));
    expect(screen.getByText('Enter an email like name@example.com')).toBeInTheDocument();

    server.use(http.post('*/api/v1/auth/password-reset/request', () => HttpResponse.json({ code: 'RATE_LIMITED', status: 429, retryAfterSeconds: 20 }, { status: 429 })));
    await userEvent.type(screen.getByLabelText('Email'), '@example.com');
    await userEvent.click(screen.getByRole('button', { name: 'Send reset link' }));
    expect(await screen.findByText(/Too many requests/)).toHaveAttribute('role', 'alert');
  });
});

describe('reset password (US-06)', () => {
  it('takes the token out of the URL, saves the new password and signs this browser out', async () => {
    const user = db.users[0];
    user.resetToken = 'tok-1';
    setSessionUserId(user.id);
    const router = renderAt('/reset-password#token=tok-1');
    const field = await screen.findByLabelText('New password');
    expect(router.state.location.hash).toBe('');
    await expectNoAxeViolations();

    await userEvent.type(field, 'short');
    await userEvent.click(screen.getByRole('button', { name: 'Save new password' }));
    expect(screen.getByText('Use at least 8 characters with a letter and a number')).toBeInTheDocument();

    await userEvent.clear(field);
    await userEvent.type(field, 'fresh-pass-1');
    await userEvent.click(screen.getByRole('button', { name: 'Save new password' }));
    expect(await screen.findByText('Password changed. Log in with your new one.')).toBeInTheDocument();
    expect(router.state.location.pathname).toBe('/login');
    expect(db.users[0].password).toBe('fresh-pass-1');
    expect(getSessionUserId()).toBeNull();
    expect(tokenStore.get()).toBeNull();
  });

  it('offers a new link when the token is used, expired or missing', async () => {
    renderAt('/reset-password#token=old');
    await userEvent.type(await screen.findByLabelText('New password'), 'fresh-pass-1');
    await userEvent.click(screen.getByRole('button', { name: 'Save new password' }));
    expect(await screen.findByRole('heading', { name: "This link doesn't work" })).toBeInTheDocument();
    await userEvent.click(screen.getByRole('link', { name: 'Get a new link' }));
    expect(await screen.findByRole('heading', { name: 'Forgot your password?' })).toBeInTheDocument();
  });
});
