import AxeBuilder from '@axe-core/playwright';
import { test as base, expect, type Page } from '@playwright/test';

/**
 * DESIGN.md §13.5: every page in the E2E run passes an automated accessibility check with no
 * serious or critical issues. Call this once a screen has finished loading.
 */
export async function expectAccessible(page: Page, screen: string): Promise<void> {
  // Sheets and toasts fade in; contrast measured mid-animation is a false failure.
  await page.waitForFunction(() => document.getAnimations().every((a) => a.playState !== 'running'), undefined, { timeout: 5_000 }).catch(() => undefined);
  const results = await new AxeBuilder({ page }).withTags(['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa']).analyze();
  const blocking = results.violations.filter((v) => v.impact === 'serious' || v.impact === 'critical');
  const summary = blocking.map((v) => `${v.id} (${v.impact}): ${v.help} → ${v.nodes.map((n) => n.target.join(' ')).join(', ')}`);
  expect(summary, `Accessibility issues on ${screen}`).toEqual([]);
}

export const test = base;
export { expect };
