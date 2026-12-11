import { ownerWithHousehold } from '../support/api';
import { expect, expectAccessible, test } from '../support/fixtures';
import { MyDayPage, TaskDetailPage } from '../pages';

const STEPS = ['Wash', 'Dry', 'Fold', 'Put away'] as const;

// PRD §7 J4 (FR-TASK-05/06).
test('J4 Laundry: steps unlock in order and the parent completes itself', async ({ page }) => {
  await ownerWithHousehold(page.request);

  const myDay = await new MyDayPage(page).open();
  await myDay.addFromTemplate('Laundry');
  await expect(myDay.taskLink('Laundry')).toHaveAccessibleName(/0 of 4 steps done/);
  await expectAccessible(page, 'S8 My Day');

  await myDay.taskLink('Laundry').click();
  const detail = new TaskDetailPage(page);
  await expect(detail.heading('Laundry')).toBeVisible();

  // Only Wash can be completed; the rest are locked.
  await expect(detail.step(1, 'Wash')).toBeEnabled();
  for (const [i, title] of STEPS.slice(1).entries()) await expect(detail.lockedStep(i + 2, title)).toBeVisible();
  await expectAccessible(page, 'S10 Task detail');

  // Completing Wash suggests a Dry reminder in 60 minutes (rule R7); accepting it creates that reminder task.
  await detail.completeStep(1, 'Wash');
  await detail.expectToast('Remind you to dry in 60 min?');
  await page.getByRole('button', { name: 'Remind me' }).filter({ visible: true }).click();
  await detail.expectToast('Reminder set');

  for (const [i, title] of STEPS.entries()) if (i > 0) await detail.completeStep(i + 1, title);

  await expect(detail.doneBadge).toBeVisible();
  await myDay.open();
  await myDay.showCompleted();
  await expect(myDay.taskLink('Laundry')).toHaveAccessibleName(/4 of 4 steps done/);
  await expect(myDay.taskLink('Dry (Laundry)')).toBeVisible();
});
