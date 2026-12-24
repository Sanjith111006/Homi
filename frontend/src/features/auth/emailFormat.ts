const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

export const EMAIL_HINT = 'Enter an email like name@example.com';

/** A quick format check; the server has the final say. */
export function emailValid(email: string): boolean {
  return EMAIL.test(email.trim()) && email.trim().length <= 254;
}
