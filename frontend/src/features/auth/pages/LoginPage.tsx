import { useState, type FormEvent } from 'react';
import { Link, useLocation, useSearchParams } from 'react-router-dom';
import { CircleCheck } from 'lucide-react';
import { Banner, Button, PasswordField, TextField } from '@/design-system';
import { useAuth } from '@/app/providers/AuthProvider';
import { isApiError } from '@/lib/errors/ApiError';
import { errorMessage } from '@/lib/errors/messages';
import { AuthLayout } from '../components/AuthLayout';
import styles from '../components/auth.module.css';

/** Set by the reset page after a new password was saved. */
function cameFromReset(state: unknown): boolean {
  return typeof state === 'object' && state !== null && 'passwordReset' in state && state.passwordReset === true;
}

/** S3 Log in (US-02). The guard returns the user to `?next=` after success. */
export function LoginPage() {
  const { login, sessionExpired } = useAuth();
  const location = useLocation();
  const [params] = useSearchParams();
  const [email, setEmail] = useState(() => params.get('email') ?? '');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string>();
  const [fieldErrors, setFieldErrors] = useState<{ email?: string; password?: string }>({});
  const [busy, setBusy] = useState(false);
  const next = params.get('next');

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    const f: typeof fieldErrors = {};
    if (!email.trim()) f.email = 'Enter your email';
    if (!password) f.password = 'Enter your password';
    setFieldErrors(f);
    setError(undefined);
    if (Object.keys(f).length) return;
    setBusy(true);
    try {
      await login(email.trim(), password);
    } catch (err) {
      if (isApiError(err) && err.code === 'INVALID_CREDENTIALS') setError('That email and password don’t match.');
      else if (isApiError(err) && err.code === 'ACCOUNT_LOCKED') {
        const mins = err.retryAfterSeconds ? Math.ceil(err.retryAfterSeconds / 60) : 15;
        setError(`Too many attempts. Try again in ${mins} minute${mins === 1 ? '' : 's'}.`);
      } else setError(errorMessage(err));
      setPassword('');
    } finally {
      setBusy(false);
    }
  };

  return (
    <AuthLayout
      documentTitle="Log in"
      title="Welcome back"
      footer={
        <>
          New to HOMI? <Link to={next ? `/signup?next=${encodeURIComponent(next)}` : '/signup'}>Create an account</Link>
        </>
      }
    >
      {cameFromReset(location.state) ? <Banner icon={CircleCheck}>Password changed. Log in with your new one.</Banner> : null}
      {sessionExpired ? <Banner tone="attention">Your session expired. Please log in again.</Banner> : null}
      <form className={styles.form} onSubmit={(e) => void submit(e)} noValidate>
        {error ? (
          <p className={`t-small ${styles.formError}`} role="alert">
            {error}
          </p>
        ) : null}
        <TextField
          label="Email"
          type="email"
          inputMode="email"
          autoComplete="email"
          autoCapitalize="none"
          spellCheck={false}
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          error={fieldErrors.email}
        />
        <PasswordField label="Password" autoComplete="current-password" value={password} onChange={(e) => setPassword(e.target.value)} error={fieldErrors.password} />
        <Link to="/forgot-password" state={{ email: email.trim() }} className={`t-small ${styles.forgot}`}>
          Forgot password?
        </Link>
        <Button type="submit" variant="primary" size="lg" fullWidth loading={busy}>
          Log in
        </Button>
      </form>
    </AuthLayout>
  );
}
