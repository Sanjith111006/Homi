import { expect, type Locator } from '@playwright/test';
import { Screen } from './base';

const WEEKDAY_LABEL: Record<string, string> = { MON: 'Mon', TUE: 'Tue', WED: 'Wed', THU: 'Thu', FRI: 'Fri', SAT: 'Sat', SUN: 'Sun' };

/** S11 HomeCare with the S12 chore form. */
export class HomeCarePage extends Screen {
  async open(): Promise<this> {
    await this.page.goto('/homecare');
    await expect(this.heading('HomeCare')).toBeVisible();
    return this;
  }

  async addWeeklyChore(chore: { title: string; category: string; weekday: string; assignee: string }): Promise<void> {
    await this.visibleButton('Add chore').click();
    const form = this.dialog;
    await form.getByLabel('Chore').fill(chore.title);
    await form.getByLabel('Category').selectOption({ label: chore.category });
    await form.getByRole('radio', { name: 'Weekly' }).click();
    // Weekly starts with the start date's weekday selected; leave exactly the requested one on.
    for (const [code, label] of Object.entries(WEEKDAY_LABEL)) {
      const chip = form.getByRole('button', { name: label, exact: true });
      const on = (await chip.getAttribute('aria-pressed')) === 'true';
      if (on !== (code === chore.weekday)) await chip.click();
    }
    await form.getByRole('radiogroup', { name: 'Assign to' }).getByRole('radio', { name: chore.assignee }).click();
    await form.getByRole('button', { name: 'Add chore' }).click();
    await this.expectToast('Chore added');
  }

  /** The completion checkbox of a chore row (named by the chore title). */
  choreCheckbox(title: string): Locator {
    return this.page.getByRole('checkbox', { name: new RegExp(`^${title}`) }).first();
  }

  async complete(title: string): Promise<void> {
    await this.choreCheckbox(title).click();
    await expect(this.choreCheckbox(title)).toBeChecked();
  }

  doneBy(firstName: string): Locator {
    return this.page.getByText(`Done by ${firstName}`).first();
  }
}

/** S13 Chore history. */
export class ChoreHistoryPage extends Screen {
  async open(): Promise<this> {
    await this.page.goto('/homecare/history');
    await expect(this.heading('Chore history')).toBeVisible();
    return this;
  }

  entry(title: string): Locator {
    return this.page.getByRole('listitem').filter({ hasText: title }).first();
  }
}
