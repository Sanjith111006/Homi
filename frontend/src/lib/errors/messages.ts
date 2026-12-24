import { isApiError } from './ApiError';

/**
 * Maps error codes to the user-facing copy in PRD §13 and DESIGN §10.3.
 * Raw server text is never shown for unknown errors (ARCHITECTURE §10.4).
 */
const MESSAGES: Record<string, string> = {
  NETWORK_ERROR: "Couldn't save. Check your connection and try again.",
  INTERNAL_ERROR: 'Something went wrong. Please try again.',
  SERVICE_UNAVAILABLE: 'Something went wrong. Please try again.',
  UNAUTHENTICATED: 'Your session expired. Please log in again.',
  TOKEN_EXPIRED: 'Your session expired. Please log in again.',
  REFRESH_INVALID: 'Your session expired. Please log in again.',
  INVALID_CREDENTIALS: 'Incorrect email or password.',
  RESET_TOKEN_INVALID: 'This reset link has expired or was already used. Get a new one.',
  ACCOUNT_LOCKED: 'Too many attempts. Try again in 15 minutes.',
  EMAIL_TAKEN: 'An account with this email already exists.',
  INVITE_CODE_INVALID: "This code isn't valid. Check with your household owner.",
  HOUSEHOLD_FULL: 'This household already has 10 members.',
  ALREADY_IN_HOUSEHOLD: "You're already in a household.",
  OWNER_CANNOT_LEAVE: 'Make another member the owner before you leave.',
  OWNER_MUST_TRANSFER: 'Make another member the owner first.',
  CONFIRMATION_MISMATCH: "The name doesn't match. Type the household name exactly.",
  HOUSEHOLD_REQUIRED: 'Set up or join a household first.',
  OWNER_ONLY: "You don't have permission to do this.",
  FORBIDDEN_ACTION: "You don't have permission to do this.",
  SYSTEM_RECIPE_READ_ONLY: "Built-in recipes can't be edited.",
  NOT_FOUND: 'This item no longer exists.',
  STALE_VERSION: 'Someone else changed this. We loaded the latest version, so please make your change again.',
  STEP_LOCKED: 'Finish the previous step first.',
  INVALID_STATE: "This can't be done right now. Refresh and try again.",
  UNDO_EXPIRED: "This can't be undone any more.",
  UNDO_CONFLICT: "Couldn't undo because things changed since. Make the change by hand.",
  DUPLICATE: 'That already exists.',
  IN_USE: "This is still in use, so it can't be deleted.",
  UNIT_INCOMPATIBLE: "These units can't be converted. Pick the item's unit.",
  FILE_TOO_LARGE: 'Photos must be JPG, PNG or WEBP under 5 MB.',
  UNSUPPORTED_FILE_TYPE: 'Photos must be JPG, PNG or WEBP under 5 MB.',
  RATE_LIMITED: 'Too many requests. Wait a moment and try again.',
  REQUEST_IN_PROGRESS: 'Still working on it. Wait a moment.',
};

export const GENERIC_ERROR = 'Something went wrong. Please try again.';

export function errorMessage(error: unknown): string {
  if (isApiError(error)) {
    // Hourly limits (password change, account deletion) can mean a long wait, so say how long.
    const longWait = error.code === 'RATE_LIMITED' && (error.retryAfterSeconds ?? 0) > 60;
    if ((error.code === 'ACCOUNT_LOCKED' || longWait) && error.retryAfterSeconds) {
      const minutes = Math.max(1, Math.ceil(error.retryAfterSeconds / 60));
      return `Too many attempts. Try again in ${minutes} min.`;
    }
    return MESSAGES[error.code] ?? (error.status === 403 ? MESSAGES.FORBIDDEN_ACTION : GENERIC_ERROR);
  }
  return GENERIC_ERROR;
}

/** Whether offering "Try again" makes sense for this error. */
export function isRetryable(error: unknown): boolean {
  return isApiError(error) && (error.isNetworkError || error.status >= 500 || error.status === 429);
}
