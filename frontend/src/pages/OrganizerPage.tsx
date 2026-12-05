import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { eventsApi } from '../api/events';
import { categoryIcon } from '../components/events/CategoryIcon';
import { EventArt } from '../components/events/EventArt';
import { EventForm } from '../components/events/EventForm';
import { StatusBadge } from '../components/ui/StatusBadge';
import { EmptyState, ErrorState, SkeletonGrid } from '../components/ui/States';
import { qk, useMyEvents } from '../hooks/queries';
import { useT } from '../i18n/I18nContext';
import { useFormat } from '../utils/format';

export function OrganizerPage() {
  const t = useT();
  const f = useFormat();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [creating, setCreating] = useState(false);
  const { data, isLoading, error, refetch } = useMyEvents();

  const create = useMutation({
    mutationFn: eventsApi.create,
    onSuccess: (ev) => {
      queryClient.invalidateQueries({ queryKey: qk.myEvents });
      navigate(`/organizer/events/${ev.id}`);
    },
  });

  const events = data?.items ?? [];
  const count = (s: string) => events.filter((e) => e.status === s).length;

  return (
    <div className="container page">
      <div className="section-head">
        <div>
          <span className="eyebrow">{t('org.eyebrow')}</span>
          <h1>{t('org.title')}</h1>
          <p>{t('org.subtitle')}</p>
        </div>
        <button className="btn btn-primary" aria-expanded={creating} onClick={() => setCreating((c) => !c)}>
          {creating ? t('common.close') : `+ ${t('org.new')}`}
        </button>
      </div>

      <div className="stats" style={{ marginBottom: '1.5rem' }}>
        <div className="stat"><div className="stat-label">{t('org.total')}</div><div className="stat-value">{events.length}</div></div>
        <div className="stat"><div className="stat-label">{t('status.PUBLISHED')}</div><div className="stat-value" style={{ color: 'var(--success)' }}>{count('PUBLISHED')}</div></div>
        <div className="stat"><div className="stat-label">{t('status.DRAFT')}</div><div className="stat-value">{count('DRAFT')}</div></div>
        <div className="stat"><div className="stat-label">{t('org.seatsOnSale')}</div><div className="stat-value">{events.filter((e) => e.status === 'PUBLISHED').reduce((s, e) => s + e.availableSeats, 0)}</div></div>
      </div>

      {creating && (
        <section className="card" style={{ marginBottom: '1.5rem', animation: 'fade-up .3s both' }} aria-labelledby="new-ev">
          <h2 id="new-ev" style={{ fontSize: 'var(--fs-xl)' }}>{t('org.new')}</h2>
          <p className="field-hint">{t('org.newHint')}</p>
          <EventForm submitLabel={t('org.createDraft')} busy={create.isPending} error={create.error} onSubmit={(b) => create.mutate(b)} />
        </section>
      )}

      {isLoading ? <SkeletonGrid count={3} height={120} /> : error ? <ErrorState error={error} onRetry={refetch} /> : events.length === 0 ? (
        <EmptyState icon="🎪" title={t('org.empty')} text={t('org.emptyText')} action={<button className="btn btn-primary" onClick={() => setCreating(true)}>+ {t('org.new')}</button>} />
      ) : (
        <div className="org-list">
          {events.map((e) => (
            <Link key={e.id} to={`/organizer/events/${e.id}`} className="org-row">
              <div className="org-thumb"><EventArt category={e.category} id={e.id} variant="-thumb" /></div>
              <div className="org-row-main">
                <b>{e.title}</b>
                <span className="faint">{categoryIcon(e.category)} {t(`category.${e.category}`)} · {f.date(e.startsAt)} · {e.venue}, {e.city}</span>
              </div>
              <span className="muted">{e.status === 'PUBLISHED' ? t('event.seatsLeft', { n: e.availableSeats }) : ''}</span>
              <StatusBadge status={e.status} />
              <span className="btn btn-secondary btn-sm">{t('org.manage')}</span>
            </Link>
          ))}
        </div>
      )}
    </div>
  );
}
