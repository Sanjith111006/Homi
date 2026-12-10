import type { FieldError, ProblemDetails } from '@/api/contract';

/** Typed error produced by the API client from a Problem Details response (API.md §5.2). */
export class ApiError extends Error {
  readonly status: number;
  readonly code: string;
  readonly fieldErrors: FieldError[];
  readonly requestId: string | null;
  readonly current: unknown;
  readonly retryAfterSeconds: number | null;
  readonly isNetworkError: boolean;

  constructor(init: {
    status: number;
    code: string;
    detail?: string;
    fieldErrors?: FieldError[];
    requestId?: string | null;
    current?: unknown;
    retryAfterSeconds?: number | null;
    isNetworkError?: boolean;
  }) {
    super(init.detail ?? init.code);
    this.name = 'ApiError';
    this.status = init.status;
    this.code = init.code;
    this.fieldErrors = init.fieldErrors ?? [];
    this.requestId = init.requestId ?? null;
    this.current = init.current;
    this.retryAfterSeconds = init.retryAfterSeconds ?? null;
    this.isNetworkError = init.isNetworkError ?? false;
  }

  static fromProblem(problem: Partial<ProblemDetails>, status: number): ApiError {
    return new ApiError({
      status,
      code: problem.code ?? (status >= 500 ? 'INTERNAL_ERROR' : 'UNKNOWN'),
      detail: problem.detail,
      fieldErrors: problem.fieldErrors,
      requestId: problem.requestId,
      current: problem.current,
      retryAfterSeconds: problem.retryAfterSeconds,
    });
  }

  static network(): ApiError {
    return new ApiError({ status: 0, code: 'NETWORK_ERROR', isNetworkError: true });
  }
}

export function isApiError(error: unknown): error is ApiError {
  return error instanceof ApiError;
}
