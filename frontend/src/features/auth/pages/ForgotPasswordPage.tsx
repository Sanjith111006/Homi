import { useEffect, useRef, useState, type FormEvent } from 'react';
import { Link, useLocation } from 'react-router-dom';
import { Button, TextField } from '@/design-system';
import { isApiError } from '@/lib/errors/ApiError';
import { errorMessage } from '@/lib/errors/messages';
import { useRequestPasswordReset } from '../api/queries';
import { AuthLayout } from '../components/AuthLayout';
import styles from '../components/auth.module.css';
import { EMAIL_HINT, emailValid } from '../emailFormat';

/** The login page passes on what was typed, in router state so the email never appears in the URL. */
function emailFrom(state: unknown): string {
  return typeof state === 'object' && state !== null && 'email' in state && typeof state.email === 'string' ? state.email : '';
}

/** Forgot password (US-06, ADR 0012). The answer is the same whether or not the account exists. */
export function ForgotPasswordPage() {
  const location = useLocation();
  const request = useRequestPasswordReset();
  const [email, setEmail] = useState(() => emailFrom(location.state));
  const [error, setError] = useState<{ email?: string; form?: string }>({});
  const [sentTo, setSentTo] = useState<string | null>(null);
  const sentRef = useRef<HTMLParagraphElement>(null);

  // The form is gone, so move focus to the message that replaced it.
  useEffect(() => {
    if (sentTo) sentRef.current?.focus();
  }, [sentTo]);

  const submit = (e: FormEvent) => {
    e.preventDefault();
    const address = email.trim();
    if (!emailValid(address)) return setError({ email: EMAIL_HINT });
    setError({});
    request.mutate(
      { email: address },
      {
        onSuccess: () => setSentTo(address),
        onError: (err) => setError(isApiError(err) && err.fieldErrors.some((f) => f.field === 'email') ? { email: EMAIL_HINT } : { form: errorMessage(err) }),
      },
    );
  };

  const footer = <Link to="/login">Back to log in</Link>;

  if (sentTo)
    return (
      <AuthLayout documentTitle="Check your email" title="Check your email" footer={footer}>
        <p ref={sentRef} tabIndex={-1} className={`t-body ${styles.message}`}>
          If <strong>{sentTo}</strong> has a HOMI account, we've sent it a link to choose a new password. The link works once, for 30 minutes.
        </p>
        <p className={`t-small t-secondary ${styles.message}`}>Nothing there? Check your spam folder and that the address is right.</p>
        <Button variant="secondary" fullWidth onClick={() => setSentTo(null)}>
          Try again
        </Button>
      </AuthLayout>
    );

  return (
    <AuthLayout documentTitle="Forgot password" title="Forgot your password?" subtitle="Enter your email and we'll send you a link to choose a new one." footer={footer}>
      <form className={styles.form} onSubmit={submit} noValidate>
        {error.form ? (
          <p className={`t-small ${styles.formError}`} role="alert">
            {error.form}
          </p>
        ) : null}
        <TextField
          label="Email"
          type="email"
          inputMode="email"
          autoComplete="email"
          autoCapitalize="none"
          spellCheck={false}
          maxLength={254}
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          error={error.email}
        />
        <Button type="submit" variant="primary" size="lg" fullWidth loading={request.isPending}>
          Send reset link
        </Button>
      </form>
    </AuthLayout>
  );
}
