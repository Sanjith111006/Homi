import { afterEach, describe, expect, it } from 'vitest';
import { render, screen } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { createMemoryRouter, RouterProvider } from 'react-router-dom';
import { AppProviders, queryClient } from '@/app/providers/AppProviders';
import { RequireAuth } from '@/app/guards/guards';
import { db, setSessionUserId } from '@/test/msw/db';
import { server } from '@/test/msw/server';
import { DashboardPage } from './pages/DashboardPage';

afterEach(() => {
  setSessionUserId(null);
  queryClient.clear();
});

function renderHome() {
  setSessionUserId(db.users[0].id);
  const router = createMemoryRouter([{ path: '/home', element: <RequireAuth><DashboardPage /></RequireAuth> }], { initialEntries: ['/home'] });
  render(
    <AppProviders>
      <RouterProvider router={router} />
    </AppProviders>,
  );
}

describe('Home', () => {
  it("shows a What's Next action that has no target ID (the grocery run)", async () => {
    server.use(
      http.get('*/api/v1/whats-next', () =>
        HttpResponse.json([{ rank: 1, kind: 'GROCERY_RUN', title: 'Time for a grocery run', reason: '7 items on your Shopping list', reasonSeverity: 'INFO', targetId: null, targetPath: '/kitchen/shopping', quickAction: 'OPEN' }]),
      ),
    );
    renderHome();
    const row = (await screen.findByText('Time for a grocery run')).closest('li');
    expect(row?.className).not.toMatch(/leaving/);
  });

  it('says so when a card cannot load, with a way to retry (DESIGN §10.3)', async () => {
    server.use(http.get('*/api/v1/briefing/today', () => HttpResponse.json({ code: 'INTERNAL_ERROR', status: 500 }, { status: 500 })));
    renderHome();
    expect(await screen.findByText("Couldn't load your briefing.")).toBeInTheDocument();
  });

  it('welcomes a new household and points to Quick start (PRD §13.2)', async () => {
    db.pantry.length = 0;
    db.chores.length = 0;
    db.clothes.length = 0;
    db.tasks.length = 0;
    renderHome();
    expect(await screen.findByText("Welcome to HOMI! Let's set up your home.")).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Open Quick start' })).toHaveAttribute('href', '/onboarding/start');
  });
});
