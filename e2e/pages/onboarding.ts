import { expect } from '@playwright/test';
import { Screen } from './base';

/** S4 Household setup: create or join. */
export class HouseholdSetupPage extends Screen {
  async expectOpen(): Promise<void> {
    await expect(this.page).toHaveURL(/\/onboarding\/household$/);
    await expect(this.heading('Set up your home')).toBeVisible();
  }

  async create(name: string): Promise<void> {
    await this.page.getByRole('button', { name: /create a household/i }).click();
    await this.page.getByLabel('Household name').fill(name);
    await this.page.getByRole('button', { name: 'Create household' }).click();
  }

  async join(code: string): Promise<void> {
    await this.page.getByRole('button', { name: /join with a code/i }).click();
    // Six boxes with auto-advance; typing into the first fills them all.
    await this.page.getByRole('textbox', { name: 'Character 1 of 6' }).click();
    await this.page.keyboard.type(code);
    await this.page.getByRole('button', { name: 'Join household' }).click();
  }
}

/** S5 Quick start. */
export class QuickStartPage extends Screen {
  async expectOpen(): Promise<void> {
    await expect(this.page).toHaveURL(/\/onboarding\/start$/);
    await expect(this.heading("Let's get you started")).toBeVisible();
  }

  async goHome(): Promise<void> {
    await this.page.getByRole('button', { name: 'Go to Home' }).or(this.page.getByRole('link', { name: 'Go to Home' })).click();
  }
}
