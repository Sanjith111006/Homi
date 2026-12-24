import { useState, type FormEvent } from 'react';
import { useNavigate } from 'react-router-dom';
import { House, KeyRound, LogOut, Users } from 'lucide-react';
import { Button, TextField } from '@/design-system';
import { useAuth, useMe } from '@/app/providers/AuthProvider';
import { isApiError } from '@/lib/errors/ApiError';
import { errorMessage } from '@/lib/errors/messages';
import { firstName } from '@/lib/format/labels';
import { useDocumentTitle } from '@/lib/hooks/useDocumentTitle';
import { DeleteAccountDialog } from '@/features/settings';
import { useCreateHousehold, useJoinHousehold } from '../api/queries';
import { CodeInput } from '../components/CodeInput';
import styles from '../components/onboarding.module.css';

type Mode = 'create' | 'join' | null;

/** S4 Household setup (US-03, US-04). */
export function HouseholdSetupPage() {
  useDocumentTitle('Set up your home');
  const me = useMe();
  const { logout } = useAuth();
  const navigate = useNavigate();
  const create = useCreateHousehold();
  const join = useJoinHousehold();
  const [mode, setMode] = useState<Mode>(null);
  const [name, setName] = useState(`${firstName(me.name)}'s home`);
  const [code, setCode] = useState('');
  const [nameError, setNameError] = useState<string>();
  const [codeError, setCodeError] = useState<string>();
  const [deleting, setDeleting] = useState(false);

  const onCreate = (e: FormEvent) => {
    e.preventDefault();
    const n = name.trim();
    if (!n) return setNameError('Enter a name for your home');
    if (n.length > 60) return setNameError('Keep the name under 60 characters');
    create.mutate(n, {
      onSuccess: (commit) => {
        commit();
        navigate('/onboarding/start', { replace: true });
      },
      onError: (err) => setNameError(errorMessage(err)),
    });
  };

  const onJoin = (e: FormEvent) => {
    e.preventDefault();
    if (code.length !== 6) return setCodeError('Enter all 6 characters of the code');
    join.mutate(code, {
      onSuccess: (commit) => {
        commit();
        navigate('/onboarding/start', { replace: true });
      },
      onError: (err) => {
        if (isApiError(err) && err.code === 'INVITE_CODE_INVALID') setCodeError("That code doesn't match a household. Check it with whoever sent it.");
        else if (isApiError(err) && err.code === 'HOUSEHOLD_FULL') setCodeError('That household is full.');
        else setCodeError(errorMessage(err));
      },
    });
  };

  return (
    <main className={styles.page}>
      <div className={styles.inner}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
          <span className={styles.brand}>
            <span className={styles.mark} aria-hidden>
              <House size={18} strokeWidth={2} />
            </span>
            HOMI
          </span>
          <Button variant="ghost" icon={LogOut} onClick={() => void logout()}>
            Log out
          </Button>
        </div>
        <div>
          <h1 className={styles.title}>Set up your home</h1>
          <p className="t-body t-secondary" style={{ margin: 'var(--space-2) 0 0' }}>
            Start a new household, or join the one your family or flatmates already made.
          </p>
        </div>
        <div className={styles.choices}>
          <section className={`${styles.choice} ${mode === 'create' ? styles.choiceOn : ''}`} aria-labelledby="create-h">
            <button type="button" className={styles.choiceButton} aria-expanded={mode === 'create'} aria-controls="create-form" onClick={() => setMode('create')}>
              <span className={styles.choiceIcon} aria-hidden>
                <House size={22} strokeWidth={1.75} />
              </span>
              <span className={styles.choiceText}>
                <span id="create-h" className="t-h3">
                  Create a household
                </span>
                <span className="t-small t-secondary">You'll be the owner and get a code to invite others.</span>
              </span>
            </button>
            {mode === 'create' ? (
              <form id="create-form" className={styles.form} onSubmit={onCreate} noValidate>
                <TextField
                  label="Household name"
                  maxLength={60}
                  autoFocus
                  value={name}
                  onChange={(e) => {
                    setName(e.target.value);
                    setNameError(undefined);
                  }}
                  error={nameError}
                />
                <Button type="submit" variant="primary" fullWidth loading={create.isPending}>
                  Create household
                </Button>
              </form>
            ) : null}
          </section>
          <section className={`${styles.choice} ${mode === 'join' ? styles.choiceOn : ''}`} aria-labelledby="join-h">
            <button type="button" className={styles.choiceButton} aria-expanded={mode === 'join'} aria-controls="join-form" onClick={() => setMode('join')}>
              <span className={styles.choiceIcon} aria-hidden>
                <Users size={22} strokeWidth={1.75} />
              </span>
              <span className={styles.choiceText}>
                <span id="join-h" className="t-h3">
                  Join with a code
                </span>
                <span className="t-small t-secondary">Ask the owner for the 6-character invite code.</span>
              </span>
            </button>
            {mode === 'join' ? (
              <form id="join-form" className={styles.form} onSubmit={onJoin} noValidate>
                <span id="code-label" className="t-label" style={{ display: 'inline-flex', gap: 'var(--space-2)', alignItems: 'center' }}>
                  <KeyRound size={16} strokeWidth={1.75} aria-hidden /> Invite code
                </span>
                <CodeInput
                  value={code}
                  onChange={(v) => {
                    setCode(v);
                    setCodeError(undefined);
                  }}
                  invalid={Boolean(codeError)}
                  labelledBy="code-label"
                  describedBy={codeError ? 'code-error' : undefined}
                />
                {codeError ? (
                  <p id="code-error" className={styles.error} role="alert">
                    {codeError}
                  </p>
                ) : null}
                <Button type="submit" variant="primary" fullWidth loading={join.isPending}>
                  Join household
                </Button>
              </form>
            ) : null}
          </section>
        </div>
        {/* Settings needs a household, so this is the only way out for someone without one (ADR 0013). */}
        <div style={{ textAlign: 'center' }}>
          <Button variant="dangerGhost" size="sm" onClick={() => setDeleting(true)}>
            Delete account
          </Button>
        </div>
        <DeleteAccountDialog open={deleting} onOpenChange={setDeleting} />
      </div>
    </main>
  );
}
