import { forwardRef, useId, useState, type InputHTMLAttributes, type ReactNode, type SelectHTMLAttributes, type TextareaHTMLAttributes } from 'react';
import { ChevronDown, CircleAlert, Eye, EyeOff, Search, X } from 'lucide-react';
import { IconButton } from '../IconButton';
import styles from './Field.module.css';

export interface FieldProps {
  label: ReactNode;
  /** Marks the field "(optional)" — HOMI marks optional fields, not required ones (DESIGN §9.1). */
  optional?: boolean;
  helper?: ReactNode;
  error?: string;
  /** Hide the visible label (only when the context labels the field, e.g. inline shopping add). */
  hideLabel?: boolean;
  children: (ids: { id: string; describedBy: string | undefined; invalid: boolean }) => ReactNode;
}

/** Label above the control, helper and error below, all programmatically linked (DESIGN §9, §13.3). */
export function Field({ label, optional, helper, error, hideLabel, children }: FieldProps) {
  const id = useId();
  const helperId = helper ? `${id}-helper` : undefined;
  const errorId = error ? `${id}-error` : undefined;
  const describedBy = [errorId, helperId].filter(Boolean).join(' ') || undefined;
  return (
    <div className={styles.field}>
      <label htmlFor={id} className={hideLabel ? 'visually-hidden' : styles.label}>
        {label}
        {optional ? <>{' '}<span className={styles.optional}>(optional)</span></> : null}
      </label>
      {children({ id, describedBy, invalid: Boolean(error) })}
      {error ? (
        <p id={errorId} className={styles.error} role="alert">
          <CircleAlert size={16} strokeWidth={1.75} aria-hidden />
          {error}
        </p>
      ) : null}
      {helper ? (
        <p id={helperId} className={styles.helper}>
          {helper}
        </p>
      ) : null}
    </div>
  );
}

type BaseFieldProps = Omit<FieldProps, 'children'>;

export interface TextFieldProps extends BaseFieldProps, Omit<InputHTMLAttributes<HTMLInputElement>, 'id'> {}

function joinIds(...ids: (string | undefined)[]) {
  const joined = ids.filter(Boolean).join(' ');
  return joined || undefined;
}

export const TextField = forwardRef<HTMLInputElement, TextFieldProps>(function TextField(
  { label, optional, helper, error, hideLabel, className, ...input },
  ref,
) {
  return (
    <Field label={label} optional={optional} helper={helper} error={error} hideLabel={hideLabel}>
      {({ id, describedBy, invalid }) => (
        <input
          ref={ref}
          id={id}
          aria-invalid={invalid || undefined}
          className={[styles.control, invalid ? styles.invalid : '', input.inputMode === 'decimal' || input.type === 'number' ? styles.numeric : '', className ?? ''].join(' ')}
          {...input}
          aria-describedby={joinIds(describedBy, input['aria-describedby'])}
        />
      )}
    </Field>
  );
});

export const PasswordField = forwardRef<HTMLInputElement, TextFieldProps>(function PasswordField(
  { label, optional, helper, error, hideLabel, className, ...input },
  ref,
) {
  const [visible, setVisible] = useState(false);
  return (
    <Field label={label} optional={optional} helper={helper} error={error} hideLabel={hideLabel}>
      {({ id, describedBy, invalid }) => (
        <div className={styles.passwordWrap}>
          <input
            ref={ref}
            id={id}
            aria-invalid={invalid || undefined}
            className={[styles.control, invalid ? styles.invalid : '', className ?? ''].join(' ')}
            {...input}
            type={visible ? 'text' : 'password'}
            aria-describedby={joinIds(describedBy, input['aria-describedby'])}
          />
          <IconButton
            className={styles.reveal}
            icon={visible ? EyeOff : Eye}
            label={visible ? 'Hide password' : 'Show password'}
            aria-pressed={visible}
            onClick={() => setVisible((v) => !v)}
          />
        </div>
      )}
    </Field>
  );
});

export interface TextAreaFieldProps extends BaseFieldProps, Omit<TextareaHTMLAttributes<HTMLTextAreaElement>, 'id'> {}

/** Minimum 3 lines, grows to 8, then scrolls (DESIGN §7.5). */
export const TextAreaField = forwardRef<HTMLTextAreaElement, TextAreaFieldProps>(function TextAreaField(
  { label, optional, helper, error, hideLabel, className, rows = 3, ...textarea },
  ref,
) {
  return (
    <Field label={label} optional={optional} helper={helper} error={error} hideLabel={hideLabel}>
      {({ id, describedBy, invalid }) => (
        <textarea
          ref={ref}
          id={id}
          rows={rows}
          aria-describedby={describedBy}
          aria-invalid={invalid || undefined}
          className={[styles.control, styles.textarea, invalid ? styles.invalid : '', className ?? ''].join(' ')}
          {...textarea}
        />
      )}
    </Field>
  );
});

export interface SelectFieldProps extends BaseFieldProps, Omit<SelectHTMLAttributes<HTMLSelectElement>, 'id'> {
  options: { value: string; label: string }[];
  placeholder?: string;
}

/** Native select: opens the native picker on mobile (DESIGN §7.5). */
export const SelectField = forwardRef<HTMLSelectElement, SelectFieldProps>(function SelectField(
  { label, optional, helper, error, hideLabel, options, placeholder, className, ...select },
  ref,
) {
  return (
    <Field label={label} optional={optional} helper={helper} error={error} hideLabel={hideLabel}>
      {({ id, describedBy, invalid }) => (
        <div className={styles.selectWrap}>
          <select
            ref={ref}
            id={id}
            aria-describedby={describedBy}
            aria-invalid={invalid || undefined}
            className={[styles.control, invalid ? styles.invalid : '', className ?? ''].join(' ')}
            {...select}
          >
            {placeholder ? <option value="">{placeholder}</option> : null}
            {options.map((o) => (
              <option key={o.value} value={o.value}>
                {o.label}
              </option>
            ))}
          </select>
          <ChevronDown size={20} strokeWidth={1.75} className={styles.chevron} aria-hidden />
        </div>
      )}
    </Field>
  );
});

export interface SearchFieldProps extends Omit<InputHTMLAttributes<HTMLInputElement>, 'value' | 'onChange' | 'type'> {
  label: string;
  value: string;
  onValueChange: (value: string) => void;
}

/** Search input with a leading icon and a clear button when filled (DESIGN §7.5). */
export function SearchField({ label, value, onValueChange, className, ...input }: SearchFieldProps) {
  const id = useId();
  return (
    <div className={styles.searchWrap}>
      <label htmlFor={id} className="visually-hidden">
        {label}
      </label>
      <Search size={20} strokeWidth={1.75} className={styles.searchIcon} aria-hidden />
      <input
        id={id}
        type="search"
        value={value}
        onChange={(e) => onValueChange(e.target.value)}
        className={[styles.control, className ?? ''].join(' ')}
        placeholder={label}
        {...input}
      />
      {value ? <IconButton className={styles.clear} icon={X} label="Clear search" onClick={() => onValueChange('')} /> : null}
    </div>
  );
}

export interface NumberUnitFieldProps extends BaseFieldProps {
  amount: string;
  onAmountChange: (value: string) => void;
  unit: string;
  onUnitChange?: (unit: string) => void;
  units: { value: string; label: string }[];
  unitDisabled?: boolean;
  onBlur?: () => void;
  name?: string;
}

/** Number field joined to a unit select on its right (DESIGN §7.5). */
export function NumberUnitField({ label, optional, helper, error, hideLabel, amount, onAmountChange, unit, onUnitChange, units, unitDisabled, onBlur, name }: NumberUnitFieldProps) {
  const unitId = useId();
  return (
    <Field label={label} optional={optional} helper={helper} error={error} hideLabel={hideLabel}>
      {({ id, describedBy, invalid }) => (
        <div className={styles.joined}>
          <input
            id={id}
            name={name}
            inputMode="decimal"
            autoComplete="off"
            value={amount}
            onChange={(e) => onAmountChange(e.target.value.replace(',', '.'))}
            onBlur={onBlur}
            aria-describedby={describedBy}
            aria-invalid={invalid || undefined}
            className={[styles.control, styles.numeric, invalid ? styles.invalid : ''].join(' ')}
          />
          <div className={styles.selectWrap}>
            <label htmlFor={unitId} className="visually-hidden">
              Unit
            </label>
            <select id={unitId} value={unit} disabled={unitDisabled} onChange={(e) => onUnitChange?.(e.target.value)} className={styles.control}>
              {units.map((u) => (
                <option key={u.value} value={u.value}>
                  {u.label}
                </option>
              ))}
            </select>
            <ChevronDown size={20} strokeWidth={1.75} className={styles.chevron} aria-hidden />
          </div>
        </div>
      )}
    </Field>
  );
}

export const fieldStyles = styles;
