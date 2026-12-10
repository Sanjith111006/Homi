import { useState, type FormEvent } from 'react';
import { Link } from 'react-router-dom';
import { Button, PasswordField, TextField } from '@/design-system';
import { useAuth } from '@/app/providers/AuthProvider';
import { isApiError } from '@/lib/errors/ApiError';
import { errorMessage } from '@/lib/errors/messages';
import { AuthLayout } from '../components/AuthLayout';
import { PasswordRules, passwordValid } from '../components/PasswordRules';
import styles from '../components/auth.module.css';

const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

/** S2 Sign up (US-01). After sign-up the guard sends the user to household setup. */
export function SignupPage() {
  const { signup } = useAuth();
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [errors, setErrors] = useState<{ name?: string; email?: string; password?: string; form?: string }>({});
  const [emailTaken, setEmailTaken] = useState(false);
  const [busy, setBusy] = useState(false);

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    const next: typeof errors = {};
    if (!name.trim()) next.name = 'Enter your name';
    else if (name.trim().length > 80) next.name = 'Keep your name under 80 characters';
    if (!EMAIL.test(email.trim())) next.email = 'Enter an email like name@example.com';
    if (!passwordValid(password)) next.password = 'Use at least 8 characters with a letter and a number';
    setErrors(next);
    setEmailTaken(false);
    if (Object.keys(next).length) {
      document.querySelector<HTMLInputElement>('form [aria-invalid="true"]')?.focus();
      return;
    }
    setBusy(true);
    try {
      await signup(name.trim(), email.trim(), password);
    } catch (err) {
      if (isApiError(err) && err.code === 'EMAIL_TAKEN') {
        setEmailTaken(true);
        setErrors({ email: 'An account with this email already exists.' });
      } else if (isApiError(err) && err.fieldErrors.length) {
        const f: typeof errors = {};
        err.fieldErrors.forEach((fe) => {
          if (fe.field === 'name' || fe.field === 'email' || fe.field === 'password') f[fe.field] = fe.message;
        });
        setErrors(f);
      } else setErrors({ form: errorMessage(err) });
    } finally {
      setBusy(false);
    }
  };

  return (
    <AuthLayout
      documentTitle="Sign up"
      title="Create your account"
      subtitle="Run your home with the people you live with."
      footer={
        <>
          Already have an account? <Link to="/login">Log in</Link>
        </>
      }
    >
      <form className={styles.form} onSubmit={(e) => void submit(e)} noValidate>
        {errors.form ? (
          <p className="t-small" role="alert" style={{ margin: 0, color: 'var(--color-danger)' }}>
            {errors.form}
          </p>
        ) : null}
        <TextField label="Name" autoComplete="name" maxLength={80} value={name} onChange={(e) => setName(e.target.value)} error={errors.name} />
        <TextField
          label="Email"
          type="email"
          inputMode="email"
          autoComplete="email"
          autoCapitalize="none"
          spellCheck={false}
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          error={errors.email}
        />
        {emailTaken ? (
          <p className="t-small" style={{ margin: 'calc(var(--space-2) * -1) 0 0' }}>
            <Link to={`/login?email=${encodeURIComponent(email.trim())}`}>Log in instead</Link>
          </p>
        ) : null}
        <PasswordField label="Password" autoComplete="new-password" maxLength={72} value={password} onChange={(e) => setPassword(e.target.value)} error={errors.password} aria-describedby="pw-rules" />
        <PasswordRules value={password} id="pw-rules" />
        <Button type="submit" variant="primary" size="lg" fullWidth loading={busy}>
          Create account
        </Button>
      </form>
    </AuthLayout>
  );
}
