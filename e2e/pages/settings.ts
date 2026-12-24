import { expect, type Locator } from '@playwright/test';
import { Screen } from './base';

/** S32 Settings. */
export class SettingsPage extends Screen {
  async open(): Promise<this> {
    await this.page.goto('/settings');
    await expect(this.heading('Settings')).toBeVisible();
    return this;
  }

  get deleteDialog(): Locator {
    return this.page.getByRole('alertdialog', { name: 'Delete your account?' });
  }

  async startDeletingAccount(): Promise<void> {
    await this.page.getByRole('button', { name: 'Delete account' }).click();
    await expect(this.deleteDialog).toBeVisible();
  }

  async confirmDeletion(password: string): Promise<void> {
    await this.deleteDialog.getByLabel('Your password').fill(password);
    await this.deleteDialog.getByRole('button', { name: 'Delete account' }).click();
  }
}
