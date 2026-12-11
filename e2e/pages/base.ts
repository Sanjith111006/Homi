import { expect, type Locator, type Page } from '@playwright/test';

/**
 * Shared helpers for every screen object. Locators use roles and accessible names only, so a
 * page object breaking usually means a screen lost its label (DESIGN.md §13).
 */
export abstract class Screen {
  constructor(readonly page: Page) {}

  /** The screen's h1. */
  heading(name: string | RegExp): Locator {
    return this.page.getByRole('heading', { level: 1, name });
  }

  /** The open sheet or dialog. */
  get dialog(): Locator {
    return this.page.getByRole('dialog');
  }

  /**
   * A button by name that is on screen right now. Desktop and mobile render different copies of
   * some actions (header button vs FAB), so pick whichever is visible.
   */
  visibleButton(name: string | RegExp): Locator {
    return this.page.getByRole('button', { name, exact: typeof name === 'string' }).filter({ visible: true }).first();
  }

  async expectToast(message: string | RegExp): Promise<void> {
    await expect(this.page.getByText(message).filter({ visible: true }).first()).toBeVisible();
  }
}
