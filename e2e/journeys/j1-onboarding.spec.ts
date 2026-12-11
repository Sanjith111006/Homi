import { Api, TEST_PASSWORD, ownerWithHousehold, uniqueEmail } from '../support/api';
import { expect, expectAccessible, test } from '../support/fixtures';
import { HomePage, HouseholdPage, HouseholdSetupPage, QuickStartPage, SignupPage } from '../pages';

// PRD §7 J1. Step 3's diet and cuisines are optional and live in Settings, so they are not part of this run.
test.describe('J1 Onboarding', () => {
  test('a new user creates a household and reaches Home', async ({ page }) => {
    const signup = await new SignupPage(page).open();
    await expectAccessible(page, 'S2 Sign up');
    await signup.signUp('Asha Rao', uniqueEmail('asha'), TEST_PASSWORD);

    const setup = new HouseholdSetupPage(page);
    await setup.expectOpen();
    await expectAccessible(page, 'S4 Household setup');
    await setup.create('Rao home');

    const quickStart = new QuickStartPage(page);
    await quickStart.expectOpen();
    await expectAccessible(page, 'S5 Quick start');
    await quickStart.goHome();

    await new HomePage(page).expectGreeting('Asha');
    await expectAccessible(page, 'S6 Home');
  });

  test('a second user joins with the invite code and is listed as a member', async ({ page, browser }) => {
    // The owner is set up through the API in a separate browser context.
    const ownerContext = await browser.newContext();
    const { home } = await ownerWithHousehold(ownerContext.request);

    await (await new SignupPage(page).open()).signUp('Ravi Kumar', uniqueEmail('ravi'), TEST_PASSWORD);
    const setup = new HouseholdSetupPage(page);
    await setup.expectOpen();
    await setup.join(home.inviteCode);

    await new QuickStartPage(page).expectOpen();
    const household = await new HouseholdPage(page).open();
    await expect(household.member('Asha Rao')).toBeVisible();
    await expect(household.member('Ravi Kumar')).toBeVisible();
    await expectAccessible(page, 'S30 Household (member view)');
    await ownerContext.close();
  });

  test('a wrong invite code shows an error and stays on setup', async ({ page }) => {
    await new Api(page.request).signUp('Meera Iyer');
    const setup = new HouseholdSetupPage(page);
    await page.goto('/onboarding/household');
    await setup.expectOpen();
    await setup.join('ZZZZZZ');
    await expect(page.getByRole('alert').filter({ hasText: /code/i })).toBeVisible();
    await setup.expectOpen();
  });
});
