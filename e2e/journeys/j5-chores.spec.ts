import { Api, ownerWithHousehold, weekdayCode } from '../support/api';
import { expect, expectAccessible, test } from '../support/fixtures';
import { ChoreHistoryPage, HomeCarePage } from '../pages';

// PRD §7 J5. The chore repeats on today's weekday so the run does not depend on the calendar.
// Not covered here: step 2 (the reminder push) and step 4 (overdue at end of day) need a controllable clock.
test('J5 Household chores: owner assigns a weekly chore, the member does it, everyone sees it', async ({ page, browser }) => {
  const { home } = await ownerWithHousehold(page.request);

  const raviContext = await browser.newContext();
  const ravi = new Api(raviContext.request);
  await ravi.signUp('Ravi Kumar');
  await ravi.joinHousehold(home.inviteCode);

  // Owner creates the chore.
  const ownerHomeCare = await new HomeCarePage(page).open();
  await ownerHomeCare.addWeeklyChore({ title: 'Clean bathroom', category: 'Cleaning', weekday: weekdayCode(), assignee: 'Ravi' });
  await expect(ownerHomeCare.choreCheckbox('Clean bathroom')).toBeVisible();
  await expectAccessible(page, 'S11 HomeCare');

  // Ravi marks it done in his own session.
  const raviPage = await raviContext.newPage();
  const raviHomeCare = await new HomeCarePage(raviPage).open();
  await raviHomeCare.complete('Clean bathroom');
  await expect(raviHomeCare.doneBy('Ravi')).toBeVisible();

  // The household sees it in chore history.
  const history = await new ChoreHistoryPage(page).open();
  await expect(history.entry('Clean bathroom')).toContainText('Done by Ravi');
  await expectAccessible(page, 'S13 Chore history');
  await raviContext.close();
});
