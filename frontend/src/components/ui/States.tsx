import type { ReactNode } from 'react';
import { ApiError } from '../../api/errors';
import { useT } from '../../i18n/I18nContext';
import type { MessageKey } from '../../i18n/en';

export function Spinner({ label }: { label?: string }) {
  const t = useT();
  return (
    <div className="state" role="status" aria-live="polite">
      <div className="spinner" />
      <span className="muted">{label ?? t('common.loading')}</span>
    </div>
  );
}

export function SkeletonGrid({ count = 6, height = 340 }: { count?: number; height?: number }) {
  return (
    <div className="grid" aria-hidden="true">
      {Array.from({ length: count }, (_, i) => (
        <div key={i} className="skeleton" style={{ height }} />
      ))}
    </div>
  );
}

interface ErrorStateProps {
  error?: unknown;
  title?: string;
  message?: string;
  code?: number;
  onRetry?: () => void;
  action?: ReactNode;
}

/** Shows any ApiError in the selected language, with the correlation id for support. */
export function ErrorState({ error, title, message, code, onRetry, action }: ErrorStateProps) {
  const t = useT();
  const apiError = error instanceof ApiError ? error : undefined;
  const status = code ?? apiError?.status;
  const text = message ?? errorText(t, error);
  const heading =
    title ??
    (status === 0 ? t('error.offlineTitle') : status === 403 ? t('auth.forbiddenTitle') : status === 404 ? t('error.notFoundTitle') : t('error.title'));
  return (
    <div className="state state-error" role="alert">
      <div className="state-icon" aria-hidden="true">{status === 403 ? '🔒' : status === 404 ? '🔎' : '!'}</div>
      <h3>{heading}</h3>
      <p>{text}</p>
      {apiError?.correlationId && (
        <p className="faint mono">{t('error.correlation')}: {apiError.correlationId}</p>
      )}
      <div className="row" style={{ justifyContent: 'center' }}>
        {onRetry && status !== 403 && status !== 404 && (
          <button className="btn btn-secondary" onClick={onRetry}>{t('common.retry')}</button>
        )}
        {action}
      </div>
    </div>
  );
}

export function EmptyState({ icon = '🎟', title, text, action }: { icon?: string; title: string; text?: string; action?: ReactNode }) {
  return (
    <div className="state">
      <div className="state-icon" aria-hidden="true">{icon}</div>
      <h3>{title}</h3>
      {text && <p>{text}</p>}
      {action}
    </div>
  );
}

export function InlineError({ error }: { error: unknown }) {
  const t = useT();
  if (!error) return null;
  const apiError = error instanceof ApiError ? error : undefined;
  return (
    <div className="alert alert-error" role="alert">
      <span aria-hidden="true">⚠</span>
      <div>
        {errorText(t, error)}
        {apiError?.correlationId && <div className="mono faint">{t('error.correlation')}: {apiError.correlationId}</div>}
      </div>
    </div>
  );
}

export function errorText(t: (k: MessageKey) => string, error: unknown): string {
  if (error instanceof ApiError) return error.messageKey ? t(error.messageKey as MessageKey) : error.message;
  if (error instanceof Error) return error.message;
  return t('error.unknown');
}
