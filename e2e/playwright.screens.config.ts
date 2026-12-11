import { defineConfig, devices } from '@playwright/test';

/**
 * Screen sweep (DESIGN.md §13.5) against the frontend in mock mode (`npm run dev` in frontend/), so every one of
 * S1–S33 has data even before its backend exists. Journeys against the real stack live in playwright.config.ts.
 */
const channel = process.env.E2E_CHANNEL;
const browser = channel ? { channel } : {};

export default defineConfig({
  testDir: './screens',
  timeout: 300_000,
  reporter: 'list',
  use: {
    baseURL: process.env.E2E_MOCK_URL ?? 'http://localhost:5173',
    timezoneId: 'Asia/Kolkata',
    locale: 'en-IN',
    screenshot: 'only-on-failure',
  },
  projects: [
    { name: 'desktop', use: { ...devices['Desktop Chrome'], ...browser } },
    { name: 'mobile-360', use: { ...devices['Pixel 7'], viewport: { width: 360, height: 780 }, ...browser } },
    // 200% browser zoom on a 1280 px window = 640 CSS px at device scale 2 (WCAG 1.4.10 reflow).
    { name: 'zoom-200', use: { ...devices['Desktop Chrome'], viewport: { width: 640, height: 400 }, deviceScaleFactor: 2, ...browser } },
  ],
});
