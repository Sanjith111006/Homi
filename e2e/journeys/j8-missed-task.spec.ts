import { isoDate, ownerWithHousehold } from '../support/api';
import { expect, expectAccessible, test } from '../support/fixtures';
import { MyDayPage } from '../pages';

// PRD §7 J8. The missed task is created through the API with yesterday's date, so no clock control is needed.
test('J8 Missed task recovery: an overdue task moves to tomorrow', async ({ page }) => {
  const { api } = await ownerWithHousehold(page.request);
  await api.createTask({ title: 'Pay electricity bill', dueDate: isoDate(-1), dueTime: '09:30' });

  const myDay = await new MyDayPage(page).open();
  await expect(myDay.taskLink('Pay electricity bill')).toBeVisible();
  await expect(page.getByRole('button', { name: 'Reschedule' })).toBeVisible();
  await expectAccessible(page, 'S8 My Day with an overdue task');

  await myDay.reschedule('Pay electricity bill', 'Tomorrow');
  await expect(myDay.taskLink('Pay electricity bill')).toBeHidden();

  // It is on tomorrow's list at the same time, and no longer overdue.
  await myDay.selectDate(isoDate(1));
  await expect(page.getByRole('checkbox', { name: /^Pay electricity bill, due .*9:30/ })).toBeVisible();
  await expect(page.getByRole('button', { name: 'Reschedule' })).toHaveCount(0);
});
