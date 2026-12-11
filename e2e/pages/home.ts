import { expect } from '@playwright/test';
import { Screen } from './base';

/** S6 Home dashboard. */
export class HomePage extends Screen {
  async open(): Promise<this> {
    await this.page.goto('/home');
    return this;
  }

  async expectGreeting(firstName: string): Promise<void> {
    await expect(this.page).toHaveURL(/\/home$/);
    await expect(this.heading(new RegExp(`^Good (morning|afternoon|evening), ${firstName}$`))).toBeVisible();
  }
}
