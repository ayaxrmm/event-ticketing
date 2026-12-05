import { useEffect, useState } from 'react';
import { useT } from '../../i18n/I18nContext';

/** A dangerous action asks once more inside the page (no blocking browser dialog). */
export function ConfirmButton({ label, question, onConfirm, busy, className = 'btn btn-danger', small }: {
  label: string; question: string; onConfirm: () => void; busy?: boolean; className?: string; small?: boolean;
}) {
  const t = useT();
  const [asking, setAsking] = useState(false);
  useEffect(() => { if (busy) setAsking(false); }, [busy]);
  const size = small ? ' btn-sm' : '';
  if (!asking) {
    return <button type="button" className={className + size} disabled={busy} onClick={() => setAsking(true)}>{busy ? t('common.working') : label}</button>;
  }
  return (
    <span className="confirm" role="group" aria-label={question}>
      <span className="confirm-q">{question}</span>
      <button type="button" className={'btn btn-danger' + size} onClick={() => onConfirm()} autoFocus>{t('common.yes')}</button>
      <button type="button" className={'btn btn-ghost' + size} onClick={() => setAsking(false)}>{t('common.no')}</button>
    </span>
  );
}
