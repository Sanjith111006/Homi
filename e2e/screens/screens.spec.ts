import AxeBuilder from '@axe-core/playwright';
import { expect, test, type Page } from '@playwright/test';

/** Fictional mock-mode account from frontend/src/test/msw (never a real one). */
const MOCK_EMAIL = 'asha@example.com';
const MOCK_PASSWORD = 'homi1234';

const PUBLIC_SCREENS: [string, string][] = [
  ['S1 Landing', '/'],
  ['S2 Sign up', '/signup'],
  ['S3 Log in', '/login'],
  ['Forgot password', '/forgot-password'],
  ['Reset password', '/reset-password#token=not-a-real-token'],
  ['Reset password, bad link', '/reset-password'],
];

const APP_SCREENS: [string, string][] = [
  ['S6 Home', '/home'],
  ['S8 My Day', '/day'],
  ['S10 Task detail', '/day/task/task-0'],
  ['S11 HomeCare', '/homecare'],
  ['S13 Chore history', '/homecare/history'],
  ['S14 Pantry', '/kitchen/pantry'],
  ['S16 Recipes', '/kitchen/recipes'],
  ['S17 Recipe detail', '/kitchen/recipes/rec-paneer-fried-rice'],
  ['S20 Meal plan', '/kitchen/meals'],
  ['S20a Find a recipe', '/kitchen/recipes/find'],
  ['S21 Custom recipe form', '/kitchen/recipes/new'],
  ['S22 Shopping list', '/kitchen/shopping'],
  ['S24 Wardrobe', '/wardrobe'],
  ['S26 Outfit options', '/wardrobe/outfits'],
  ['S27 Saved outfits', '/wardrobe/saved'],
  ['S34 Travel', '/wardrobe/travel'],
  ['S28 Smart Home', '/devices'],
  ['S29 Device detail', '/devices/dev-0'],
  ['S30 Notifications', '/notifications'],
  ['S31 Household', '/household'],
  ['S32 Settings', '/settings'],
  ['More', '/more'],
  ['S33 Not found', '/no-such-page'],
];

/** Sheets reached from a screen by a visible button. S7 What's Next is a Home card; S19 needs a cooked meal. */
const SHEETS: [string, string, RegExp][] = [
  ['S9 Task form', '/day', /^Add task$/],
  ['S12 Chore form', '/homecare', /^Add chore$/],
  ['S15 Pantry item form', '/kitchen/pantry', /^Add (item|to pantry)$/],
  ['S25 Add clothing', '/wardrobe', /^Add (item|clothes|clothing)$/],
  ['S18 Cook this', '/kitchen/recipes/rec-paneer-fried-rice', /^Cook this$/],
  ['S23 Restock confirmation', '/kitchen/shopping', /^Done shopping/],
];

async function settle(page: Page) {
  await expect(page.locator('h1').first()).toBeVisible({ timeout: 15_000 });
  await page.waitForFunction(() => document.querySelectorAll('[aria-busy="true"]').length === 0, undefined, { timeout: 15_000 }).catch(() => undefined);
  await page.waitForTimeout(300);
}

/** Every problem found on one screen, as readable lines. */
async function audit(page: Page, screen: string): Promise<string[]> {
  const problems: string[] = [];
  const axe = await new AxeBuilder({ page }).withTags(['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa']).analyze();
  for (const v of axe.violations.filter((x) => x.impact === 'serious' || x.impact === 'critical')) {
    problems.push(`${screen}: axe ${v.id} (${v.impact}) ${v.help} → ${v.nodes.slice(0, 3).map((n) => n.target.join(' ')).join(' | ')}`);
  }
  const overflow = await page.evaluate(() => {
    const root = document.documentElement;
    const extra = root.scrollWidth - root.clientWidth;
    if (extra <= 1) return null;
    const culprits = [...document.querySelectorAll<HTMLElement>('body *')]
      .filter((el) => el.getBoundingClientRect().right > root.clientWidth + 1 && getComputedStyle(el).position !== 'fixed')
      .slice(0, 3)
      .map((el) => `${el.tagName.toLowerCase()}.${[...el.classList].join('.')}`);
    return `${extra}px wider than the screen (${culprits.join(', ')})`;
  });
  if (overflow) problems.push(`${screen}: horizontal scroll, ${overflow}`);
  const h1s = await page.locator('h1').count();
  if (h1s !== 1) problems.push(`${screen}: ${h1s} h1 elements (want 1)`);
  return problems;
}

test('every screen passes axe, reflows and has one h1', async ({ page }) => {
  const problems: string[] = [];

  for (const [name, path] of PUBLIC_SCREENS) {
    await page.goto(path);
    await settle(page);
    problems.push(...(await audit(page, name)));
  }

  await page.goto('/login');
  await page.getByLabel('Email').fill(MOCK_EMAIL);
  await page.getByLabel('Password', { exact: true }).fill(MOCK_PASSWORD);
  await page.getByRole('button', { name: /^log in$/i }).click();
  await expect(page).toHaveURL(/\/home$/);

  for (const [name, path] of APP_SCREENS) {
    await page.goto(path);
    await settle(page);
    problems.push(...(await audit(page, name)));
  }

  for (const [name, path, button] of SHEETS) {
    await page.goto(path);
    await settle(page);
    const open = page.getByRole('button', { name: button }).filter({ visible: true }).first();
    if ((await open.count()) === 0) {
      problems.push(`${name}: no visible button matching ${button} on ${path}`);
      continue;
    }
    await open.click();
    await expect(page.getByRole('dialog')).toBeVisible();
    await page.waitForTimeout(300);
    problems.push(...(await audit(page, name)).filter((p) => !p.includes('h1 elements')));
  }

  expect(problems, problems.join('\n')).toEqual([]);
});

test('keyboard focus is always visible (WCAG 2.4.7)', async ({ page }, info) => {
  test.skip(info.project.name !== 'desktop', 'Tab order is the same at every width; checked once on desktop.');
  const problems: string[] = [];
  await page.goto('/login');
  await page.getByLabel('Email').fill(MOCK_EMAIL);
  await page.getByLabel('Password', { exact: true }).fill(MOCK_PASSWORD);
  await page.getByRole('button', { name: /^log in$/i }).click();
  await expect(page).toHaveURL(/\/home$/);

  for (const [name, path] of APP_SCREENS) {
    await page.goto(path);
    await settle(page);
    await page.locator('body').click({ position: { x: 1, y: 1 } });
    const seen = new Set<string>();
    for (let i = 0; i < 30; i++) {
      await page.keyboard.press('Tab');
      const info = await page.evaluate(() => {
        const el = document.activeElement as HTMLElement | null;
        if (!el || el === document.body) return null;
        const r = el.getBoundingClientRect();
        const hasOutline = (node: Element) => {
          const cs = getComputedStyle(node);
          return cs.outlineStyle !== 'none' && parseFloat(cs.outlineWidth) > 0;
        };
        // The ring may be drawn on the row around a link (ListRow) or on a box inside a control (locked Checkbox).
        const around = [el, el.parentElement, el.parentElement?.parentElement, el.parentElement?.parentElement?.parentElement].filter((n): n is HTMLElement => Boolean(n));
        // A box-shadow counts only on the element itself: cards nearby carry a resting shadow.
        const ring = getComputedStyle(el).boxShadow !== 'none' || around.some(hasOutline) || [...el.querySelectorAll('*')].some(hasOutline);
        const label = `${el.tagName.toLowerCase()}[${(el.getAttribute('aria-label') ?? el.textContent ?? '').trim().slice(0, 30)}]`;
        return { label, ring, visible: r.width > 0 && r.height > 0 };
      });
      if (!info) continue;
      if (seen.has(info.label)) continue;
      seen.add(info.label);
      if (!info.visible) problems.push(`${name}: focus on an invisible element ${info.label}`);
      else if (!info.ring) problems.push(`${name}: no focus ring on ${info.label}`);
    }
  }
  expect(problems, problems.join('\n')).toEqual([]);
});
