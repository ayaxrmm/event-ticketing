import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useMemo, useState, type FormEvent } from 'react';
import { Link, useParams } from 'react-router-dom';
import { eventsApi } from '../api/events';
import type { EventRequest } from '../api/types';
import { EventForm } from '../components/events/EventForm';
import { ConfirmButton } from '../components/ui/ConfirmButton';
import { SeatLegend, SeatMap } from '../components/seats/SeatMap';
import { buildSections, seatStats } from '../components/seats/seatModel';
import { TextField } from '../components/ui/Field';
import { StatusBadge } from '../components/ui/StatusBadge';
import { ErrorState, InlineError, Spinner } from '../components/ui/States';
import { qk, useEvent, useSeats } from '../hooks/queries';
import { useT } from '../i18n/I18nContext';
import { useFormat } from '../utils/format';

export function ManageEventPage() {
  const id = Number(useParams().id);
  const t = useT();
  const queryClient = useQueryClient();
  const event = useEvent(id);
  const seats = useSeats(id);
  const [flash, setFlash] = useState<string>();
  const [section, setSection] = useState<string | null>(null);

  const refresh = () => {
    queryClient.invalidateQueries({ queryKey: qk.event(id) });
    queryClient.invalidateQueries({ queryKey: ['events'] });
  };
  const update = useMutation({ mutationFn: (b: EventRequest) => eventsApi.update(id, b), onSuccess: () => { refresh(); setFlash(t('org.saved')); } });
  const publish = useMutation({ mutationFn: () => eventsApi.publish(id), onSuccess: () => { refresh(); setFlash(t('org.publishedOk')); } });
  const cancel = useMutation({ mutationFn: () => eventsApi.cancel(id), onSuccess: () => { refresh(); setFlash(t('org.cancelledOk')); } });

  const sections = useMemo(() => buildSections(seats.data ?? []), [seats.data]);
  const stats = useMemo(() => seatStats(seats.data ?? []), [seats.data]);

  if (event.isLoading) return <div className="container page"><Spinner /></div>;
  if (event.error || !event.data) return <div className="container page"><ErrorState error={event.error} onRetry={event.refetch} /></div>;
  const e = event.data;
  const isDraft = e.status === 'DRAFT';

  return (
    <div className="container page">
      <Link to="/organizer" className="btn btn-ghost btn-sm" style={{ marginBottom: '1rem' }}>← {t('org.title')}</Link>
      <div className="section-head">
        <div>
          <div className="row"><StatusBadge status={e.status} />{e.status === 'PUBLISHED' && <Link className="link" to={`/events/${e.id}`}>{t('org.viewPublic')} ↗</Link>}</div>
          <h1 style={{ marginTop: '.5rem' }}>{e.title}</h1>
        </div>
        <div className="row">
          {isDraft && (
            <button className="btn btn-primary" disabled={publish.isPending || stats.total === 0} title={stats.total === 0 ? t('org.needSeats') : undefined} onClick={() => publish.mutate()}>
              {publish.isPending ? t('common.working') : t('org.publish')}
            </button>
          )}
          {e.status !== 'CANCELLED' && (
            <ConfirmButton label={t('org.cancelEvent')} question={t('org.cancelConfirm')} busy={cancel.isPending} onConfirm={() => cancel.mutate()} />
          )}
        </div>
      </div>

      {flash && <div className="alert alert-success" role="status" style={{ marginBottom: '1rem' }}><span aria-hidden="true">✓</span>{flash}</div>}
      <InlineError error={publish.error ?? cancel.error} />
      {isDraft && stats.total === 0 && <div className="alert alert-info" style={{ marginBottom: '1rem' }}><span aria-hidden="true">ℹ</span>{t('org.needSeats')}</div>}

      <div className="stats" style={{ margin: '1rem 0 1.5rem' }}>
        <div className="stat"><div className="stat-label">{t('org.totalSeats')}</div><div className="stat-value">{stats.total}</div></div>
        <div className="stat"><div className="stat-label">{t('status.AVAILABLE')}</div><div className="stat-value" style={{ color: 'var(--success)' }}>{stats.available}</div></div>
        <div className="stat"><div className="stat-label">{t('status.HELD')}</div><div className="stat-value" style={{ color: 'var(--warning)' }}>{stats.held}</div></div>
        <div className="stat"><div className="stat-label">{t('status.SOLD')}</div><div className="stat-value" style={{ color: 'var(--accent)' }}>{stats.sold}</div></div>
      </div>

      <div className="dash-grid">
        <section className="card" aria-labelledby="details">
          <h2 id="details" style={{ fontSize: 'var(--fs-xl)' }}>{t('org.details')}</h2>
          {e.status === 'CANCELLED' ? <p className="muted">{t('event.cancelledNote')}</p> : (
            <EventForm key={e.id + e.title} initial={e} submitLabel={t('org.save')} busy={update.isPending} error={update.error} onSubmit={(b) => update.mutate(b)} lockDates={e.status === 'PUBLISHED'} />
          )}
        </section>
        <section className="card" aria-labelledby="addseats">
          <h2 id="addseats" style={{ fontSize: 'var(--fs-xl)' }}>{t('org.addSeats')}</h2>
          {isDraft ? <AddSeatsForm eventId={id} /> : <p className="muted">{t('org.seatsLocked')}</p>}
        </section>
      </div>

      <section className="card" style={{ marginTop: '1.5rem' }} aria-labelledby="map">
        <h2 id="map" style={{ fontSize: 'var(--fs-xl)' }}>{t('org.seatMap')}</h2>
        {seats.isLoading ? <Spinner /> : seats.error ? <ErrorState error={seats.error} onRetry={seats.refetch} /> : stats.total === 0 ? <p className="muted">{t('seats.none')}</p> : (
          <>
            <SeatLegend sections={sections} active={section} onSelect={setSection} />
            <SeatMap sections={sections} selected={new Set()} onToggle={() => undefined} disabled activeSection={section} />
          </>
        )}
      </section>
    </div>
  );
}

function AddSeatsForm({ eventId }: { eventId: number }) {
  const t = useT();
  const f = useFormat();
  const queryClient = useQueryClient();
  const [v, setV] = useState({ section: '', rows: '2', seatsPerRow: '10', price: '', currency: 'KZT' });
  const [done, setDone] = useState<number>();
  const add = useMutation({
    mutationFn: () => eventsApi.addSeats(eventId, { section: v.section.trim(), rows: Number(v.rows), seatsPerRow: Number(v.seatsPerRow), price: Number(v.price), currency: v.currency }),
    onSuccess: (created) => {
      setDone(created.length);
      setV({ ...v, section: '', price: '' });
      queryClient.invalidateQueries({ queryKey: qk.seats(eventId) });
      queryClient.invalidateQueries({ queryKey: qk.event(eventId) });
    },
  });
  const set = (k: keyof typeof v) => (e: React.ChangeEvent<HTMLInputElement>) => setV({ ...v, [k]: e.target.value });
  const rows = Number(v.rows) || 0;
  const per = Number(v.seatsPerRow) || 0;
  const valid = v.section.trim() && rows >= 1 && rows <= 26 && per >= 1 && per <= 100 && Number(v.price) >= 0 && v.price !== '' && /^[A-Z]{3}$/.test(v.currency);

  function submit(e: FormEvent) { e.preventDefault(); if (valid) add.mutate(); }

  return (
    <form className="stack" onSubmit={submit} noValidate>
      <TextField label={t('org.section')} placeholder="VIP" value={v.section} onChange={set('section')} maxLength={20} required />
      <div className="form-grid">
        <TextField label={t('org.rows')} type="number" min={1} max={26} value={v.rows} onChange={set('rows')} hint="1–26 (A–Z)" />
        <TextField label={t('org.perRow')} type="number" min={1} max={100} value={v.seatsPerRow} onChange={set('seatsPerRow')} hint="1–100" />
      </div>
      <div className="form-grid">
        <TextField label={t('org.price')} type="number" min={0} step="0.01" value={v.price} onChange={set('price')} required />
        <TextField label={t('org.currency')} value={v.currency} onChange={(e) => setV({ ...v, currency: e.target.value.toUpperCase().slice(0, 3) })} />
      </div>
      <p className="field-hint" style={{ margin: 0 }}>{t('org.preview', { n: rows * per, total: f.money(rows * per * (Number(v.price) || 0), v.currency || 'KZT') })}</p>
      <InlineError error={add.error} />
      {done !== undefined && !add.error && <div className="alert alert-success" role="status"><span aria-hidden="true">✓</span>{t('org.seatsAdded', { n: done })}</div>}
      <div><button className="btn btn-primary" disabled={!valid || add.isPending}>{add.isPending ? t('common.working') : t('org.addBlock')}</button></div>
    </form>
  );
}
