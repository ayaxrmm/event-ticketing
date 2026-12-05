import { useState, type FormEvent } from 'react';
import { ApiError } from '../../api/errors';
import { EVENT_CATEGORIES, type EventRequest, type EventResponse } from '../../api/types';
import { useT } from '../../i18n/I18nContext';
import { toIso, toLocalInput } from '../../utils/format';
import { SelectField, TextAreaField, TextField } from '../ui/Field';
import { InlineError } from '../ui/States';

interface Props {
  initial?: EventResponse;
  submitLabel: string;
  busy: boolean;
  error: unknown;
  onSubmit: (body: EventRequest) => void;
  lockDates?: boolean;
}

export function EventForm({ initial, submitLabel, busy, error, onSubmit, lockDates }: Props) {
  const t = useT();
  const [v, setV] = useState({
    title: initial?.title ?? '',
    description: initial?.description ?? '',
    category: initial?.category ?? 'CONCERT',
    venue: initial?.venue ?? '',
    city: initial?.city ?? '',
    startsAt: initial ? toLocalInput(initial.startsAt) : '',
    endsAt: initial ? toLocalInput(initial.endsAt) : '',
  });
  const [errors, setErrors] = useState<Record<string, string>>({});
  const serverErrors = error instanceof ApiError ? error.fieldErrors : {};
  const err = (k: string) => errors[k] ?? serverErrors[k];
  const set = (k: keyof typeof v) => (e: React.ChangeEvent<HTMLInputElement | HTMLSelectElement | HTMLTextAreaElement>) => setV({ ...v, [k]: e.target.value });

  function submit(e: FormEvent) {
    e.preventDefault();
    const x: Record<string, string> = {};
    if (!v.title.trim()) x.title = t('form.required');
    if (!v.venue.trim()) x.venue = t('form.required');
    if (!v.city.trim()) x.city = t('form.required');
    if (!v.startsAt) x.startsAt = t('form.required');
    else if (new Date(v.startsAt) <= new Date()) x.startsAt = t('form.future');
    if (!v.endsAt) x.endsAt = t('form.required');
    else if (v.startsAt && new Date(v.endsAt) <= new Date(v.startsAt)) x.endsAt = t('form.endAfterStart');
    setErrors(x);
    if (Object.keys(x).length) return;
    onSubmit({ ...v, title: v.title.trim(), startsAt: toIso(v.startsAt), endsAt: toIso(v.endsAt) });
  }

  return (
    <form className="stack" onSubmit={submit} noValidate>
      <TextField label={t('org.fTitle')} value={v.title} onChange={set('title')} error={err('title')} maxLength={200} required />
      <TextAreaField label={t('org.fDescription')} value={v.description} onChange={set('description')} error={err('description')} maxLength={2000} />
      <div className="form-grid">
        <SelectField label={t('events.category')} value={v.category} onChange={set('category')}>
          {EVENT_CATEGORIES.map((c) => <option key={c} value={c}>{t(`category.${c}`)}</option>)}
        </SelectField>
        <TextField label={t('event.venue')} value={v.venue} onChange={set('venue')} error={err('venue')} required />
        <TextField label={t('events.city')} value={v.city} onChange={set('city')} error={err('city')} required />
      </div>
      <div className="form-grid">
        <TextField label={t('org.fStarts')} type="datetime-local" value={v.startsAt} onChange={set('startsAt')} error={err('startsAt')} disabled={lockDates} hint={lockDates ? t('org.datesLocked') : undefined} required />
        <TextField label={t('org.fEnds')} type="datetime-local" value={v.endsAt} onChange={set('endsAt')} error={err('endsAt')} disabled={lockDates} required />
      </div>
      <InlineError error={error} />
      <div><button className="btn btn-primary" disabled={busy}>{busy ? t('common.working') : submitLabel}</button></div>
    </form>
  );
}
