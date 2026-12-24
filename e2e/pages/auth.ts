import { expect, type Locator, type Page } from '@playwright/test';
import { Screen } from './base';

/**
 * Submits a form until `outcome` shows. The auth endpoints share a limit of 10 requests a minute per client (API.md
 * §12.1) and a full run sends more than that, so on "Too many requests" wait and try again, as the message says.
 */
async function submitUntil(page: Page, submit: () => Promise<void>, outcome: Locator): Promise<void> {
  const limited = page.getByText(/too many requests/i);
  for (let attempt = 0; attempt < 5; attempt++) {
    await submit();
    await expect(outcome.or(limited).first()).toBeVisible({ timeout: 15_000 });
    if (await outcome.isVisible()) return;
    await page.waitForTimeout(15_000);
  }
  throw new Error('Stayed rate limited');
}

/** S2 Sign up. */
export class SignupPage extends Screen {
  async open(): Promise<this> {
    await this.page.goto('/signup');
    await expect(this.heading(/create your account|sign up/i)).toBeVisible();
    return this;
  }

  async signUp(name: string, email: string, password: string): Promise<void> {
    await this.page.getByLabel('Name').fill(name);
    await this.page.getByLabel('Email').fill(email);
    await this.page.getByLabel('Password', { exact: true }).fill(password);
    const submit = this.page.getByRole('button', { name: /^(sign up|create account)$/i });
    const limited = this.page.getByText(/too many requests/i);
    // Sign-up is limited to 10 a minute per client (API.md §12.1) and a full run signs up more than that.
    // Do what the message tells a person to do: wait, then try again.
    for (let attempt = 0; attempt < 5; attempt++) {
      await submit.click();
      const outcome = await Promise.race([
        this.page.waitForURL((url) => !url.pathname.startsWith('/signup'), { timeout: 15_000 }).then(() => 'done' as const),
        limited.waitFor({ timeout: 15_000 }).then(() => 'limited' as const),
      ]);
      if (outcome === 'done') return;
      await this.page.waitForTimeout(15_000);
    }
    throw new Error('Sign-up stayed rate limited');
  }
}

/** S3 Log in. */
export class LoginPage extends Screen {
  async open(): Promise<this> {
    await this.page.goto('/login');
    return this;
  }

  async logIn(email: string, password: string): Promise<void> {
    await this.page.getByLabel('Email').fill(email);
    await this.page.getByLabel('Password', { exact: true }).fill(password);
    await this.page.getByRole('button', { name: /^log in$/i }).click();
  }

  async expectWrongCredentials(email: string, password: string): Promise<void> {
    await submitUntil(this.page, () => this.logIn(email, password), this.page.getByText(/email and password don.t match/i));
  }

  async forgotPassword(): Promise<ForgotPasswordPage> {
    await this.page.getByRole('link', { name: 'Forgot password?' }).click();
    await expect(this.heading('Forgot your password?')).toBeVisible();
    return new ForgotPasswordPage(this.page);
  }
}

/** Forgot password (US-06). */
export class ForgotPasswordPage extends Screen {
  /** Sends the form and checks the answer, which never says whether the account exists. */
  async send(email: string): Promise<void> {
    await this.page.getByLabel('Email').fill(email);
    await submitUntil(this.page, () => this.page.getByRole('button', { name: 'Send reset link' }).click(), this.heading('Check your email'));
    await expect(this.page.getByText(`If ${email} has a HOMI account`)).toBeVisible();
  }
}

/** Reset password, opened from the emailed link (US-06). */
export class ResetPasswordPage extends Screen {
  async open(token: string): Promise<this> {
    await this.page.goto(`/reset-password#token=${token}`);
    await expect(this.heading('Choose a new password')).toBeVisible();
    return this;
  }

  async expectLinkRefused(password: string): Promise<void> {
    await this.page.getByLabel('New password', { exact: true }).fill(password);
    await submitUntil(this.page, () => this.page.getByRole('button', { name: 'Save new password' }).click(), this.heading("This link doesn't work"));
    await expect(this.page.getByRole('link', { name: 'Get a new link' })).toBeVisible();
  }
}
