import { useMemo, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import type { SeatResponse } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import { categoryIcon } from '../components/events/CategoryIcon';
import { EventArt } from '../components/events/EventArt';
import { SeatLegend, SeatMap } from '../components/seats/SeatMap';
import { buildSections, MAX_SEATS_PER_BOOKING, seatStats } from '../components/seats/seatModel';
import { StatusBadge } from '../components/ui/StatusBadge';
import { ErrorState, Spinner } from '../components/ui/States';
import { useEvent, useSeats } from '../hooks/queries';
import { useT } from '../i18n/I18nContext';
import { useFormat } from '../utils/format';

export function EventDetailsPage() {
  const id = Number(useParams().id);
  const t = useT();
  const f = useFormat();
  const navigate = useNavigate();
  const { hasRole } = useAuth();
  const event = useEvent(id);
  // seats are refreshed every 15 s, so seats taken by other customers disappear without a reload
  const seats = useSeats(id, 15000);
  const [selected, setSelected] = useState<Map<number, SeatResponse>>(new Map());
  const [activeSection, setActiveSection] = useState<string | null>(null);
  const [limitHit, setLimitHit] = useState(false);

  const sections = useMemo(() => buildSections(seats.data ?? []), [seats.data]);
  const stats = useMemo(() => seatStats(seats.data ?? []), [seats.data]);
  const selectedIds = useMemo(() => new Set(selected.keys()), [selected]);

  // drop selected seats that became unavailable after a refresh
  const liveSelected = [...selected.values()].filter((s) => seats.data?.find((x) => x.id === s.id)?.status === 'AVAILABLE');
  const total = liveSelected.reduce((sum, s) => sum + Number(s.price), 0);
  const currency = liveSelected[0]?.currency ?? seats.data?.[0]?.currency ?? 'KZT';

  function toggle(seat: SeatResponse) {
    setSelected((prev) => {
      const next = new Map(prev);
      if (next.has(seat.id)) next.delete(seat.id);
      else if (next.size >= MAX_SEATS_PER_BOOKING) { setLimitHit(true); return prev; }
      else next.set(seat.id, seat);
      setLimitHit(false);
      return next;
    });
  }

  if (event.isLoading) return <div className="container page"><Spinner /></div>;
  if (event.error || !event.data) return <div className="container page"><ErrorState error={event.error} onRetry={event.refetch} action={<Link to="/events" className="btn btn-secondary">{t('events.back')}</Link>} /></div>;

  const e = event.data;
  const bookable = e.status === 'PUBLISHED' && new Date(e.startsAt) > new Date();
  const canBook = hasRole('CUSTOMER', 'ADMIN');
  const soldPct = stats.total ? Math.round(((stats.sold + stats.held) / stats.total) * 100) : 0;

  return (
    <div className="container page">
      <Link to="/events" className="btn btn-ghost btn-sm" style={{ marginBottom: '1rem' }}>← {t('events.back')}</Link>
      <header className="event-hero">
        <EventArt category={e.category} id={e.id} variant="-detail" />
        <div className="event-hero-body">
          <div className="row">
            <span className="badge">{categoryIcon(e.category)} {t(`category.${e.category}`)}</span>
            {e.status !== 'PUBLISHED' && <StatusBadge status={e.status} />}
          </div>
          <h1>{e.title}</h1>
          <div className="hero-meta">
            <span>📅 {f.date(e.startsAt)}</span>
            <span>🕒 {f.time(e.startsAt)} – {f.time(e.endsAt)}</span>
            <span>📍 {e.venue}, {e.city}</span>
          </div>
        </div>
      </header>

      <div className="event-layout">
        <div className="stack" style={{ ['--gap' as string]: '1.5rem' }}>
          {e.description && (
            <section className="card">
              <h2 style={{ fontSize: 'var(--fs-xl)' }}>{t('event.about')}</h2>
              <p className="muted" style={{ margin: 0, whiteSpace: 'pre-line' }}>{e.description}</p>
            </section>
          )}

          <section className="card" aria-labelledby="seat-title">
            <div className="spread" style={{ marginBottom: '1rem' }}>
              <h2 id="seat-title" style={{ fontSize: 'var(--fs-xl)', margin: 0 }}>{t('seats.title')}</h2>
              {seats.isFetching && !seats.isLoading && <span className="faint" style={{ fontSize: 'var(--fs-xs)' }}>{t('seats.refreshing')}</span>}
            </div>
            {seats.isLoading ? <Spinner /> : seats.error ? <ErrorState error={seats.error} onRetry={seats.refetch} /> : stats.total === 0 ? (
              <p className="muted">{t('seats.none')}</p>
            ) : (
              <>
                <SeatLegend sections={sections} active={activeSection} onSelect={setActiveSection} />
                {!bookable && <div className="alert alert-info" style={{ marginBottom: '1rem' }}><span aria-hidden="true">ℹ</span>{e.status === 'CANCELLED' ? t('event.cancelledNote') : e.status === 'DRAFT' ? t('event.draftNote') : t('event.pastNote')}</div>}
                <SeatMap sections={sections} selected={selectedIds} onToggle={toggle} disabled={!bookable || !canBook} activeSection={activeSection} />
              </>
            )}
          </section>
        </div>

        <aside className="event-aside stack">
          <section className="card" aria-labelledby="sel-title">
            <h2 id="sel-title" style={{ fontSize: 'var(--fs-xl)' }}>{t('seats.yourSelection')}</h2>
            {liveSelected.length === 0 ? (
              <p className="muted">{bookable ? t('seats.pickHint', { max: MAX_SEATS_PER_BOOKING }) : t('seats.notBookable')}</p>
            ) : (
              <ul className="selection-list" aria-live="polite">
                {liveSelected.map((s) => (
                  <li key={s.id}>
                    <span><b>{s.section}</b> · {t('seats.row')} {s.row}, {t('seats.seat')} {s.number}</span>
                    <span className="row" style={{ ['--gap' as string]: '0.25rem' }}>
                      {f.money(s.price, s.currency)}
                      <button aria-label={t('seats.remove', { seat: s.label })} onClick={() => toggle(s)}>×</button>
                    </span>
                  </li>
                ))}
              </ul>
            )}
            {limitHit && <p className="field-error" role="alert">{t('seats.limit', { max: MAX_SEATS_PER_BOOKING })}</p>}
            <div className="total-line" style={{ marginTop: '1rem' }}>
              <span className="muted">{t('checkout.total')}</span>
              <b>{f.money(total, currency)}</b>
            </div>
            {!canBook && bookable && <p className="field-hint" style={{ marginTop: '.75rem' }}>{t('seats.customerOnly')}</p>}
            <button
              className="btn btn-primary btn-lg btn-block"
              style={{ marginTop: '1rem' }}
              disabled={!bookable || !canBook || liveSelected.length === 0}
              onClick={() => navigate(`/checkout?event=${e.id}&seats=${liveSelected.map((s) => s.id).join(',')}`)}
            >
              {t('seats.continue')} →
            </button>
          </section>

          <section className="card">
            <ul className="info-list">
              <li><span className="ico" aria-hidden="true">🎟</span><div><small>{t('event.available')}</small>{stats.available} / {stats.total}</div></li>
              <li><span className="ico" aria-hidden="true">🔥</span><div style={{ flex: 1 }}><small>{t('event.booked')}</small>{soldPct}%<div className="progress" style={{ marginTop: '.4rem' }}><span style={{ width: `${soldPct}%` }} /></div></div></li>
              <li><span className="ico" aria-hidden="true">🏛</span><div><small>{t('event.venue')}</small>{e.venue}, {e.city}</div></li>
            </ul>
          </section>
        </aside>
      </div>
    </div>
  );
}
