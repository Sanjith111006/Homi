import { Api, TEST_PASSWORD, ownerWithHousehold, uniqueEmail } from '../support/api';
import { expect, expectAccessible, test } from '../support/fixtures';
import { LoginPage, ResetPasswordPage, SettingsPage } from '../pages';

// US-06 (ADR 0012) and DR-03 (ADR 0013). The API never reveals a reset token, so the emailed link itself is covered
// by the backend's PasswordResetIntegrationTest and the frontend's reset.test.tsx.
test.describe('Account', () => {
  // Leaves time to wait out the sign-in rate limit when the whole suite runs.
  test.setTimeout(180_000);

  test('forgot password gives the same answer for an unknown email, and a bad link offers a new one', async ({ page }) => {
    const email = uniqueEmail('nobody');
    const forgot = await (await new LoginPage(page).open()).forgotPassword();
    await expectAccessible(page, 'Forgot password');
    await forgot.send(email);

    const reset = await new ResetPasswordPage(page).open('not-a-real-token');
    await expect(page).toHaveURL(/\/reset-password$/);
    await expectAccessible(page, 'Reset password');
    await reset.expectLinkRefused(TEST_PASSWORD);
  });

  test('a member deletes their account with their password and can no longer log in', async ({ page, browser }) => {
    const ownerContext = await browser.newContext();
    const { home, api: ownerApi } = await ownerWithHousehold(ownerContext.request);
    const api = new Api(page.request);
    const ravi = await api.signUp('Ravi Kumar');
    await api.joinHousehold(home.inviteCode);

    const settings = await new SettingsPage(page).open();
    await settings.startDeletingAccount();
    await expectAccessible(page, 'Delete account dialog');
    await settings.confirmDeletion('wrong-pass-1');
    await expect(settings.deleteDialog.getByText("That password isn't right")).toBeVisible();
    await settings.confirmDeletion(ravi.password);

    await expect(page).toHaveURL(/\/login$/);
    await settings.expectToast('Your account was deleted');
    await new LoginPage(page).expectWrongCredentials(ravi.email, ravi.password);
    const { members } = await ownerApi.get<{ members: { name: string }[] }>('/household');
    expect(members.map((m) => m.name)).toEqual(['Asha Rao']);
    await ownerContext.close();
  });

  test('an owner with other members is sent to Household first', async ({ page, browser }) => {
    const { home } = await ownerWithHousehold(page.request);
    const memberContext = await browser.newContext();
    const member = new Api(memberContext.request);
    await member.signUp('Ravi Kumar');
    await member.joinHousehold(home.inviteCode);

    await new SettingsPage(page).open();
    await expect(page.getByText(/Make another member the owner before you delete your account/)).toBeVisible();
    await page.getByRole('link', { name: 'Go to Household' }).click();
    await expect(page).toHaveURL(/\/household$/);
    await memberContext.close();
  });
});
