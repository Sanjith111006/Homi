import { defineConfig, devices } from '@playwright/test';

/**
 * Journeys J1–J8 against the full stack (ARCHITECTURE.md §16.1).
 *
 * E2E_BASE_URL   where the SPA is served. Default: the Docker image on :8080.
 *                Use http://localhost:5173 with `npm run dev:api` in frontend/ while developing.
 * E2E_CHANNEL    optional browser channel, e.g. `chrome` to use the installed Google Chrome
 *                instead of Playwright's own Chromium.
 */
const baseURL = process.env.E2E_BASE_URL ?? 'http://localhost:8080';
const channel = process.env.E2E_CHANNEL;

export default defineConfig({
  testDir: './journeys',
  fullyParallel: true,
  // Auth calls are rate limited per client IP (API.md §12.1); more workers only means more waiting.
  workers: 2,
  timeout: 120_000,
  forbidOnly: Boolean(process.env.CI),
  retries: process.env.CI ? 1 : 0,
  reporter: process.env.CI ? [['list'], ['html', { open: 'never' }]] : 'list',
  use: {
    baseURL,
    // Every test household is created in this zone, so "today" means the same day in the browser and the API.
    timezoneId: 'Asia/Kolkata',
    locale: 'en-IN',
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
  },
  projects: [
    { name: 'desktop', use: { ...devices['Desktop Chrome'], ...(channel ? { channel } : {}) } },
    // DESIGN.md §13.5: every screen is checked at 360 px.
    { name: 'mobile', use: { ...devices['Pixel 7'], viewport: { width: 360, height: 780 }, ...(channel ? { channel } : {}) } },
  ],
});
