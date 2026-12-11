import { expect } from '@playwright/test';
import { Screen } from './base';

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
}
