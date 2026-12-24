import { useEffect, useState, type FormEvent } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { Button, LinkButton, PasswordField } from '@/design-system';
import { useAuth } from '@/app/providers/AuthProvider';
import { isApiError } from '@/lib/errors/ApiError';
import { errorMessage } from '@/lib/errors/messages';
import { useConfirmPasswordReset } from '../api/queries';
import { AuthLayout } from '../components/AuthLayout';
import { PasswordRules, passwordValid } from '../components/PasswordRules';
import styles from '../components/auth.module.css';

const RULES_MESSAGE = 'Use at least 8 characters with a letter and a number';

function tokenFrom(hash: string): string | null {
  return new URLSearchParams(hash.replace(/^#/, '')).get('token') || null;
}

/**
 * Choose a new password, opened from the emailed link `/reset-password#token=…` (US-06, API.md §8.1).
 * The token is kept in memory and taken out of the address bar at once, so it stays out of the history.
 * There is no guard: the link must also work in a browser that is still signed in.
 */
export function ResetPasswordPage() {
  const location = useLocation();
  const navigate = useNavigate();
  const { endSession } = useAuth();
  const confirm = useConfirmPasswordReset();
  const [token, setToken] = useState(() => tokenFrom(location.hash));
  const [password, setPassword] = useState('');
  const [error, setError] = useState<{ password?: string; form?: string }>({});

  useEffect(() => {
    const next = tokenFrom(location.hash);
    if (!next) return;
    // Also runs when a second link is opened in the same tab.
    setToken(next);
    setError({});
    navigate(location.pathname, { replace: true });
  }, [location.hash, location.pathname, navigate]);

  const submit = (e: FormEvent) => {
    e.preventDefault();
    if (!token) return;
    if (!passwordValid(password)) return setError({ password: RULES_MESSAGE });
    setError({});
    confirm.mutate(
      { token, newPassword: password },
      {
        onSuccess: () => {
          // The server ended every session, including one in this browser.
          endSession();
          navigate('/login', { replace: true, state: { passwordReset: true } });
        },
        onError: (err) => {
          const fields = isApiError(err) ? err.fieldErrors.map((f) => f.field) : [];
          if (isApiError(err) && (err.code === 'RESET_TOKEN_INVALID' || fields.includes('token'))) setToken(null);
          else if (fields.includes('newPassword')) setError({ password: RULES_MESSAGE });
          else setError({ form: errorMessage(err) });
        },
      },
    );
  };

  const footer = <Link to="/login">Back to log in</Link>;

  if (!token)
    return (
      <AuthLayout documentTitle="Reset password" title="This link doesn't work" footer={footer}>
        <p className={`t-body ${styles.message}`} role="alert">
          Reset links work once, for 30 minutes. Open the link in your email again, or get a new one.
        </p>
        <LinkButton to="/forgot-password" variant="primary" size="lg" fullWidth>
          Get a new link
        </LinkButton>
      </AuthLayout>
    );

  return (
    <AuthLayout documentTitle="Reset password" title="Choose a new password" subtitle="You'll be signed out on all your devices." footer={footer}>
      <form className={styles.form} onSubmit={submit} noValidate>
        {error.form ? (
          <p className={`t-small ${styles.formError}`} role="alert">
            {error.form}
          </p>
        ) : null}
        <PasswordField label="New password" autoComplete="new-password" maxLength={72} value={password} onChange={(e) => setPassword(e.target.value)} error={error.password} aria-describedby="reset-pw-rules" />
        <PasswordRules value={password} id="reset-pw-rules" />
        <Button type="submit" variant="primary" size="lg" fullWidth loading={confirm.isPending}>
          Save new password
        </Button>
      </form>
    </AuthLayout>
  );
}
