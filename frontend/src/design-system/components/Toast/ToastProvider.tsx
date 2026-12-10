import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState, type ReactNode } from 'react';
import { CircleAlert, CircleCheck, Info, Undo2, X, type LucideIcon } from 'lucide-react';
import styles from './Toast.module.css';

export interface ToastLine {
  icon?: LucideIcon;
  text: string;
}

export interface ToastOptions {
  message: string;
  tone?: 'default' | 'success' | 'error' | 'info';
  /** One line per changed module, for the linked-change toast (DESIGN §7.13). */
  lines?: ToastLine[];
  /** At most one action (DESIGN §7.19). */
  action?: { label: string; onAction: () => void; isUndo?: boolean };
  /** ms; defaults: 3 s, 8 s with an Undo action, 6 s for errors, sticky for errors with Retry. */
  duration?: number;
}

interface ActiveToast extends ToastOptions {
  id: number;
}

interface ToastApi {
  show: (options: ToastOptions) => void;
  dismiss: () => void;
}

const ToastContext = createContext<ToastApi | null>(null);

function defaultDuration(t: ToastOptions): number | null {
  if (t.duration !== undefined) return t.duration;
  if (t.tone === 'error') return t.action ? null : 6000;
  if (t.action) return 8000;
  return 3000;
}

/** One toast at a time; a new one replaces the old one. Pauses while hovered or focused (DESIGN §7.19, §13.2). */
export function ToastProvider({ children }: { children: ReactNode }) {
  const [toast, setToast] = useState<ActiveToast | null>(null);
  const [leaving, setLeaving] = useState(false);
  const [paused, setPaused] = useState(false);
  const counter = useRef(0);
  const remaining = useRef<number | null>(null);
  const startedAt = useRef(0);

  const dismiss = useCallback(() => {
    setLeaving(true);
    setTimeout(() => {
      setToast(null);
      setLeaving(false);
    }, 200);
  }, []);

  const show = useCallback((options: ToastOptions) => {
    counter.current += 1;
    const next = { ...options, id: counter.current };
    remaining.current = defaultDuration(next);
    setLeaving(false);
    setToast(next);
  }, []);

  useEffect(() => {
    if (!toast || paused || remaining.current === null) return;
    startedAt.current = Date.now();
    const id = setTimeout(dismiss, remaining.current);
    return () => {
      clearTimeout(id);
      if (remaining.current !== null) remaining.current -= Date.now() - startedAt.current;
    };
  }, [toast, paused, dismiss]);

  const api = useMemo(() => ({ show, dismiss }), [show, dismiss]);
  const isError = toast?.tone === 'error';
  const Icon = toast?.tone === 'error' ? CircleAlert : toast?.tone === 'info' ? Info : toast?.tone === 'success' ? CircleCheck : null;

  return (
    <ToastContext.Provider value={api}>
      {children}
      {/* Separate live regions: polite for feedback, assertive for errors (DESIGN §13.4). */}
      <div className={styles.region} aria-live="polite" role="status">
        {toast && !isError ? renderToast() : null}
      </div>
      <div className={styles.region} aria-live="assertive" role="alert">
        {toast && isError ? renderToast() : null}
      </div>
    </ToastContext.Provider>
  );

  function renderToast() {
    if (!toast) return null;
    return (
      <div
        key={toast.id}
        className={[styles.toast, leaving ? styles.leaving : '', isError ? styles.error : ''].join(' ')}
        onMouseEnter={() => setPaused(true)}
        onMouseLeave={() => setPaused(false)}
        onFocus={() => setPaused(true)}
        onBlur={() => setPaused(false)}
      >
        {Icon ? <Icon size={20} strokeWidth={1.75} className={styles.icon} aria-hidden /> : null}
        <div className={styles.body}>
          <p className={toast.lines?.length ? styles.title : undefined}>{toast.message}</p>
          {toast.lines?.length ? (
            <ul className={styles.lines}>
              {toast.lines.map((line) => {
                const LineIcon = line.icon;
                return (
                  <li key={line.text} className={styles.line}>
                    {LineIcon ? <LineIcon size={16} strokeWidth={1.75} aria-hidden /> : null}
                    {line.text}
                  </li>
                );
              })}
            </ul>
          ) : null}
        </div>
        <div className={styles.actions}>
          {toast.action ? (
            <button
              type="button"
              className={styles.action}
              onClick={() => {
                toast.action?.onAction();
                dismiss();
              }}
            >
              {toast.action.isUndo ? <Undo2 size={16} strokeWidth={2} aria-hidden /> : null}
              {toast.action.label}
            </button>
          ) : null}
          <button type="button" className={styles.close} aria-label="Dismiss" onClick={dismiss}>
            <X size={18} strokeWidth={1.75} aria-hidden />
          </button>
        </div>
      </div>
    );
  }
}

export function useToast(): ToastApi {
  const ctx = useContext(ToastContext);
  if (!ctx) throw new Error('useToast must be used inside ToastProvider');
  return ctx;
}
