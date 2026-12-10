import type { FieldValues, Path, UseFormSetError } from 'react-hook-form';
import { isApiError } from './ApiError';

const FIELD_CODE_MESSAGES: Record<string, string> = {
  REQUIRED: 'Fill this in',
  TOO_SHORT: 'This is too short',
  TOO_LONG: 'This is too long',
  INVALID_FORMAT: 'Check the format',
  INVALID_VALUE: 'Pick one of the options',
  OUT_OF_RANGE: 'Enter a value in range',
  MUST_BE_FUTURE: 'Pick a time in the future',
  MUST_MATCH: 'Fill in both fields',
};

/**
 * Applies server `fieldErrors` to a React Hook Form instance (DESIGN §9.3).
 * Returns true if at least one error was mapped onto a field.
 */
export function applyServerFieldErrors<T extends FieldValues>(
  error: unknown,
  setError: UseFormSetError<T>,
  fieldMap: Partial<Record<string, Path<T>>> = {},
  codeMessages: Partial<Record<string, { field: Path<T>; message: string }>> = {},
): boolean {
  if (!isApiError(error)) return false;
  const special = codeMessages[error.code];
  if (special) {
    setError(special.field, { type: 'server', message: special.message }, { shouldFocus: true });
    return true;
  }
  let mapped = false;
  for (const fe of error.fieldErrors) {
    const field = (fieldMap[fe.field] ?? fe.field) as Path<T>;
    setError(field, { type: 'server', message: FIELD_CODE_MESSAGES[fe.code] ?? 'Check this field' }, { shouldFocus: !mapped });
    mapped = true;
  }
  return mapped;
}
