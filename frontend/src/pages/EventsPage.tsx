import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { EVENT_CATEGORIES, type EventCategory } from '../api/types';
import { categoryIcon } from '../components/events/CategoryIcon';
import { EventCard } from '../components/events/EventCard';
import { TextField } from '../components/ui/Field';
import { Pagination } from '../components/ui/Pagination';
import { EmptyState, ErrorState, SkeletonGrid } from '../components/ui/States';
import { useEvents } from '../hooks/queries';
import { useT } from '../i18n/I18nContext';

const PAGE_SIZE = 9;

export function EventsPage() {
  const t = useT();
  const [params, setParams] = useSearchParams();
  const q = params.get('q') ?? '';
  const city = params.get('city') ?? '';
  const category = (params.get('category') as EventCategory | null) ?? undefined;
  const page = Number(params.get('page') ?? 0);

  // the inputs update the URL with a small delay, so we do not send a request on every key press
  const [qInput, setQInput] = useState(q);
  const [cityInput, setCityInput] = useState(city);
  useEffect(() => {
    const id = setTimeout(() => update({ q: qInput, city: cityInput, page: '' }), 350);
    return () => clearTimeout(id);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [qInput, cityInput]);

  function update(next: Record<string, string | undefined>) {
    const p = new URLSearchParams(params);
    for (const [k, v] of Object.entries(next)) (v ? p.set(k, v) : p.delete(k));
    if (p.toString() !== params.toString()) setParams(p, { replace: true });
  }

  const { data, isLoading, isFetching, error, refetch } = useEvents({
    q: q || undefined, city: city || undefined, category, status: 'PUBLISHED', page, size: PAGE_SIZE,
  });

  return (
    <div className="container page">
      <div className="section-head">
        <div>
          <span className="eyebrow">{t('events.eyebrow')}</span>
          <h1>{t('events.title')}</h1>
          <p>{t('events.subtitle')}</p>
        </div>
        {data && <span className="muted">{t('events.found', { n: data.totalElements })}</span>}
      </div>

      <div className="card card-tight" style={{ marginBottom: '1.5rem' }}>
        <div className="filters">
          <TextField label={t('events.search')} placeholder={t('events.searchPlaceholder')} value={qInput} onChange={(e) => setQInput(e.target.value)} type="search" />
          <TextField label={t('events.city')} placeholder="Almaty" value={cityInput} onChange={(e) => setCityInput(e.target.value)} />
          <button className="btn btn-ghost" onClick={() => { setQInput(''); setCityInput(''); setParams({}, { replace: true }); }}>{t('events.reset')}</button>
        </div>
        <div className="chips" role="group" aria-label={t('events.category')}>
          <button className="chip" aria-pressed={!category} onClick={() => update({ category: undefined, page: '' })}>{t('common.all')}</button>
          {EVENT_CATEGORIES.map((c) => (
            <button key={c} className="chip" aria-pressed={category === c} onClick={() => update({ category: c, page: '' })}>
              {categoryIcon(c)} {t(`category.${c}`)}
            </button>
          ))}
        </div>
      </div>

      <div aria-busy={isFetching} aria-live="polite">
        {isLoading ? <SkeletonGrid /> : error ? <ErrorState error={error} onRetry={refetch} /> : data && data.items.length > 0 ? (
          <>
            <div className="grid" style={{ opacity: isFetching ? 0.6 : 1, transition: 'opacity .2s' }}>
              {data.items.map((e, i) => <EventCard key={e.id} event={e} index={i} />)}
            </div>
            <Pagination page={data} onChange={(p) => { update({ page: p ? String(p) : '' }); window.scrollTo({ top: 0, behavior: 'smooth' }); }} />
          </>
        ) : (
          <EmptyState icon="🔍" title={t('events.emptyTitle')} text={t('events.emptyFiltered')} />
        )}
      </div>
    </div>
  );
}
