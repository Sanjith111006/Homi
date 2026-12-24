import { forwardRef, type ButtonHTMLAttributes, type ReactNode } from 'react';
import { Link, type LinkProps } from 'react-router-dom';
import type { LucideIcon } from 'lucide-react';
import { Spinner } from '../Spinner';
import { Tooltip } from '../Tooltip';
import { useWriteBlocked } from '../WriteGuard';
import styles from './Button.module.css';

export type ButtonVariant = 'primary' | 'secondary' | 'ghost' | 'danger' | 'dangerGhost';
export type ButtonSize = 'lg' | 'md' | 'sm';

interface CommonProps {
  variant?: ButtonVariant;
  size?: ButtonSize;
  /** Leading icon; icons sit before the label (DESIGN §7.1). */
  icon?: LucideIcon;
  /** Only for "View all"-style links. */
  trailingIcon?: LucideIcon;
  fullWidth?: boolean;
  children: ReactNode;
}

export function buttonClassName(variant: ButtonVariant = 'primary', size: ButtonSize = 'md', fullWidth = false, extra = ''): string {
  return [styles.button, styles[variant], styles[size], fullWidth ? styles.full : '', extra].filter(Boolean).join(' ');
}

export interface ButtonProps extends CommonProps, Omit<ButtonHTMLAttributes<HTMLButtonElement>, 'children'> {
  loading?: boolean;
  /** Saves something, so it is off while offline (DESIGN §10.3). Submit buttons are writes by default. */
  write?: boolean;
}

/** The only button (DESIGN §7.1). One primary per view. */
export const Button = forwardRef<HTMLButtonElement, ButtonProps>(function Button(
  { variant = 'primary', size = 'md', icon: Icon, trailingIcon: Trailing, fullWidth, loading = false, disabled, className, children, type = 'button', write = type === 'submit', onClick, ...rest },
  ref,
) {
  const iconSize = size === 'lg' ? 20 : 18;
  const reason = useWriteBlocked();
  const blocked = write && reason !== null;
  const button = (
    <button
      ref={ref}
      type={type}
      className={buttonClassName(variant, size, fullWidth, [loading ? styles.loading : '', className ?? ''].join(' '))}
      disabled={disabled || loading}
      aria-busy={loading || undefined}
      {...rest}
      // aria-disabled keeps it focusable, so the tooltip can say why.
      aria-disabled={blocked || rest['aria-disabled']}
      onClick={blocked ? (e) => e.preventDefault() : onClick}
    >
      {loading ? <Spinner size={size === 'lg' ? 20 : 16} /> : Icon ? <Icon size={iconSize} strokeWidth={1.75} className={styles.icon} aria-hidden /> : null}
      {children}
      {Trailing && !loading ? <Trailing size={iconSize} strokeWidth={1.75} className={styles.icon} aria-hidden /> : null}
    </button>
  );
  return blocked ? <Tooltip content={reason}>{button}</Tooltip> : button;
});

export interface LinkButtonProps extends CommonProps, Omit<LinkProps, 'children'> {}

/** A router link that looks like a button. */
export function LinkButton({ variant = 'secondary', size = 'md', icon: Icon, trailingIcon: Trailing, fullWidth, className, children, ...rest }: LinkButtonProps) {
  const iconSize = size === 'lg' ? 20 : 18;
  return (
    <Link className={buttonClassName(variant, size, fullWidth, className)} {...rest}>
      {Icon ? <Icon size={iconSize} strokeWidth={1.75} className={styles.icon} aria-hidden /> : null}
      {children}
      {Trailing ? <Trailing size={iconSize} strokeWidth={1.75} className={styles.icon} aria-hidden /> : null}
    </Link>
  );
}
