import { expect, type Locator } from '@playwright/test';
import { Screen } from './base';

/** S8 My Day, with the S9 task form and template picker. */
export class MyDayPage extends Screen {
  async open(): Promise<this> {
    await this.page.goto('/day');
    await expect(this.heading('My Day')).toBeVisible();
    return this;
  }

  /** A group section: Overdue, Today, Anytime or Completed. */
  group(name: 'Overdue' | 'Today' | 'Anytime' | 'Completed'): Locator {
    return this.page.getByRole('region', { name: new RegExp(`^${name}`) }).or(
      this.page.locator('section').filter({ has: this.page.getByRole('heading', { name: new RegExp(`^${name}`) }) }),
    ).first();
  }

  /** The row link that opens a task (its name starts with the title). */
  taskLink(title: string): Locator {
    return this.page.getByRole('link', { name: new RegExp(`^${escape(title)}(,|$)`) });
  }

  async addFromTemplate(templateName: string): Promise<void> {
    await this.visibleButton('Add task').click();
    await this.dialog.getByRole('button', { name: 'Use a template' }).click();
    await this.dialog.getByRole('list', { name: 'Templates' }).getByRole('button', { name: new RegExp(`^${escape(templateName)}`) }).click();
    await this.dialog.getByRole('button', { name: 'Add task' }).click();
    await this.expectToast('Task added');
  }

  async addTask(title: string): Promise<void> {
    await this.visibleButton('Add task').click();
    await this.dialog.getByLabel('Title').fill(title);
    await this.dialog.getByRole('button', { name: 'Add task' }).click();
    await this.expectToast('Task added');
  }

  /** The Completed group starts collapsed (DESIGN §15.3). */
  async showCompleted(): Promise<void> {
    const toggle = this.page.getByRole('button', { name: /^Completed/ });
    if ((await toggle.getAttribute('aria-expanded')) !== 'true') await toggle.click();
  }

  /** Pick a day on the date strip; `iso` is YYYY-MM-DD. Options are named like "Sat 12 December". */
  async selectDate(iso: string): Promise<void> {
    const d = new Date(`${iso}T00:00:00Z`);
    const part = (o: Intl.DateTimeFormatOptions) => new Intl.DateTimeFormat('en-GB', { ...o, timeZone: 'UTC' }).format(d);
    const name = `${part({ weekday: 'short' })} ${part({ day: 'numeric' })} ${part({ month: 'long' })}`;
    await this.page.getByRole('option', { name: new RegExp(`^${name}`) }).click();
  }

  /** J8: open the reschedule sheet from an overdue row and pick an option. */
  async reschedule(title: string, option: 'Later today' | 'Tomorrow'): Promise<void> {
    const row = this.page.getByRole('listitem').filter({ has: this.taskLink(title) });
    await row.getByRole('button', { name: 'Reschedule' }).click();
    await expect(this.dialog.getByRole('heading', { name: 'Reschedule' })).toBeVisible();
    await this.dialog.getByRole('button', { name: new RegExp(`^${option}`) }).click();
    await expect(this.dialog).toBeHidden();
  }
}

/** S10 Task detail. */
export class TaskDetailPage extends Screen {
  /** An unlocked step checkbox: "Step 1: Wash". */
  step(order: number, title: string): Locator {
    return this.page.getByRole('checkbox', { name: `Step ${order}: ${title}` });
  }

  /** A locked step announces itself as "Step 2: Dry, locked, …". */
  lockedStep(order: number, title: string): Locator {
    return this.page.getByRole('button', { name: new RegExp(`^Step ${order}: ${escape(title)}, locked`) });
  }

  async completeStep(order: number, title: string): Promise<void> {
    await this.step(order, title).click();
    await expect(this.step(order, title)).toBeChecked();
  }

  get doneBadge(): Locator {
    return this.page.getByText('Done', { exact: true }).filter({ visible: true }).first();
  }
}

function escape(s: string): string {
  return s.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
}
