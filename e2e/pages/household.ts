import { expect, type Locator } from '@playwright/test';
import { Screen } from './base';

/** S30 Household. */
export class HouseholdPage extends Screen {
  async open(): Promise<this> {
    await this.page.goto('/household');
    await expect(this.page.getByRole('heading', { name: 'Members' })).toBeVisible();
    return this;
  }

  member(name: string): Locator {
    return this.page.getByRole('listitem').filter({ hasText: name });
  }
}
