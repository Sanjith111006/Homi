import { describe, expect, it } from 'vitest';
import { render, screen } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router-dom';
import userEvent from '@testing-library/user-event';
import { AppProviders } from '@/app/providers/AppProviders';
import { PublicOnly, RequireAuth, safeNext } from '@/app/guards/guards';
import { CodeInput } from '@/features/onboarding';
import { passwordValid } from './components/PasswordRules';
import { LoginPage } from './pages/LoginPage';
import { useState } from 'react';

describe('password rules (US-01)', () => {
  it('needs 8+ characters with a letter and a number', () => {
    expect(passwordValid('short1')).toBe(false);
    expect(passwordValid('longenough')).toBe(false);
    expect(passwordValid('12345678')).toBe(false);
    expect(passwordValid('homi1234')).toBe(true);
  });
});

describe('safeNext', () => {
  it('only allows same-app paths', () => {
    expect(safeNext('/kitchen/pantry?x=1')).toBe('/kitchen/pantry?x=1');
    expect(safeNext('https://evil.example')).toBeNull();
    expect(safeNext('//evil.example')).toBeNull();
    expect(safeNext(null)).toBeNull();
  });
});

function CodeHarness() {
  const [v, setV] = useState('');
  return (
    <>
      <span id="lbl">Invite code</span>
      <CodeInput value={v} onChange={setV} labelledBy="lbl" />
      <output>{v}</output>
    </>
  );
}

describe('CodeInput', () => {
  it('uppercases, auto-advances and accepts a pasted code', async () => {
    render(<CodeHarness />);
    const first = screen.getByRole('textbox', { name: 'Character 1 of 6' });
    await userEvent.type(first, 'k7');
    expect(screen.getByRole('status')).toHaveTextContent('K7');
    expect(screen.getByRole('textbox', { name: 'Character 3 of 6' })).toHaveFocus();
    await userEvent.click(first);
    await userEvent.paste('k7p-2qx');
    expect(screen.getByRole('status')).toHaveTextContent('K7P2QX');
  });
});

describe('log in against the mock API', () => {
  it('shows an error for a wrong password, then returns to the requested page', async () => {
    const router = createMemoryRouter(
      [
        { path: '/login', element: <PublicOnly><LoginPage /></PublicOnly> },
        { path: '/kitchen/pantry', element: <RequireAuth><h1>Pantry screen</h1></RequireAuth> },
        { path: '/home', element: <h1>Home screen</h1> },
      ],
      { initialEntries: ['/login?next=%2Fkitchen%2Fpantry'] },
    );
    render(
      <AppProviders>
        <RouterProvider router={router} />
      </AppProviders>,
    );
    const email = await screen.findByLabelText('Email');
    await userEvent.type(email, 'asha@example.com');
    await userEvent.type(screen.getByLabelText('Password'), 'wrong-pass1');
    await userEvent.click(screen.getByRole('button', { name: 'Log in' }));
    expect(await screen.findByText(/email and password don.t match/i)).toHaveAttribute('role', 'alert');

    await userEvent.type(screen.getByLabelText('Password'), 'homi1234');
    await userEvent.click(screen.getByRole('button', { name: 'Log in' }));
    expect(await screen.findByRole('heading', { name: 'Pantry screen' })).toBeInTheDocument();
  });
});
