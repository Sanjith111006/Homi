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

  // Step 4 of J4 (suggest a Dry reminder) needs the NEXT_STEP_REMINDER suggestion, which the API does not send yet.
  for (const [i, title] of STEPS.entries()) await detail.completeStep(i + 1, title);

  await expect(detail.doneBadge).toBeVisible();
  await myDay.open();
  await myDay.showCompleted();
  await expect(myDay.taskLink('Laundry')).toHaveAccessibleName(/4 of 4 steps done/);
});
