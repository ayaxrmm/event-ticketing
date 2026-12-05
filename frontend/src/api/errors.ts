import axios from 'axios';

/*
 * Every service answers errors as RFC 7807 ProblemDetail:
 * { status, title, detail, errors?: { field: message }, correlationId? }
 * ApiError keeps what the UI needs, including the correlation id, so a user can quote it to support.
 */
export class ApiError extends Error {
  constructor(
    message: string,
    readonly status: number,
    readonly fieldErrors: Record<string, string> = {},
    readonly correlationId?: string,
    /** i18n key of a generic message, used when the server sent no detail. */
    readonly messageKey?: string,
  ) {
    super(message);
    this.name = 'ApiError';
  }

  get isNetwork() { return this.status === 0; }
  get isUnauthorized() { return this.status === 401; }
  get isForbidden() { return this.status === 403; }
  get isNotFound() { return this.status === 404; }
  get isConflict() { return this.status === 409; }
  get isUnavailable() { return this.status === 503 || this.status === 502 || this.status === 504; }
}

const FALLBACK: Record<number, string> = {
  0: 'Cannot reach the server. Check that the backend is running.',
  400: 'The request is not valid.',
  401: 'Please sign in to continue.',
  403: 'You do not have permission to do this.',
  404: 'We could not find what you were looking for.',
  409: 'This action conflicts with the current state. Please refresh and try again.',
  500: 'Something went wrong on our side. Please try again.',
  502: 'The service is temporarily unavailable. Please try again in a moment.',
  503: 'The service is temporarily unavailable. Please try again in a moment.',
  504: 'The service took too long to answer. Please try again.',
};

export function toApiError(error: unknown): ApiError {
  if (error instanceof ApiError) return error;
  if (axios.isAxiosError(error)) {
    if (!error.response) {
      return new ApiError(FALLBACK[0], 0, {}, undefined, 'error.0');
    }
    const { status, data, headers } = error.response;
    const body = (data && typeof data === 'object' ? data : {}) as Record<string, unknown>;
    const detail = typeof body.detail === 'string' && body.detail ? body.detail : undefined;
    const message = detail ?? FALLBACK[status] ?? `Request failed (${status}).`;
    const fieldErrors = (body.errors && typeof body.errors === 'object' ? body.errors : {}) as Record<string, string>;
    const correlationId =
      (typeof body.correlationId === 'string' ? body.correlationId : undefined) ??
      (headers?.['x-correlation-id'] as string | undefined);
    const messageKey = detail ? undefined : FALLBACK[status] ? `error.${status}` : 'error.unknown';
    return new ApiError(message, status, fieldErrors, correlationId, messageKey);
  }
  return new ApiError(error instanceof Error ? error.message : 'Unexpected error', -1);
}
