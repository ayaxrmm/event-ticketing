import { useState } from 'react';
import { Link } from 'react-router-dom';
import type { BookingStatus, PaymentResponse, PaymentStatus } from '../api/types';
import { EventName } from '../components/ui/EventName';
import { Pagination } from '../components/ui/Pagination';
import { StatusBadge } from '../components/ui/StatusBadge';
import { EmptyState, ErrorState, Spinner } from '../components/ui/States';
import { Tabs, useTab } from '../components/ui/Tabs';
import { useAttempts, useLogins, useMe, useMyBookings, usePayments } from '../hooks/queries';
import { useT } from '../i18n/I18nContext';
import { shortId, useFormat } from '../utils/format';

const TABS = ['bookings', 'payments', 'profile'] as const;

export function AccountPage() {
  const t = useT();
  const [tab, setTab] = useTab(TABS, 'bookings');
  const me = useMe();
  return (
    <div className="container page">
      <div className="section-head">
        <div>
          <span className="eyebrow">{t('account.eyebrow')}</span>
          <h1>{me.data ? t('account.hello', { name: me.data.fullName }) : t('account.title')}</h1>
        </div>
        <Link to="/events" className="btn btn-primary">{t('account.findEvents')}</Link>
      </div>
      <Tabs label={t('account.title')} value={tab} onChange={setTab} tabs={TABS.map((id) => ({ id, label: t(`account.tab.${id}`) }))} />
      <div style={{ marginTop: '1.5rem' }} role="tabpanel">
        {tab === 'bookings' && <BookingsTab />}
        {tab === 'payments' && <PaymentsTab />}
        {tab === 'profile' && <ProfileTab />}
      </div>
    </div>
  );
}

const BOOKING_FILTERS: (BookingStatus | undefined)[] = [undefined, 'CONFIRMED', 'PENDING', 'CANCELLED'];

function BookingsTab() {
  const t = useT();
  const f = useFormat();
  const [status, setStatus] = useState<BookingStatus>();
  const [page, setPage] = useState(0);
  const { data, isLoading, error, refetch, isFetching } = useMyBookings({ status, page, size: 8 });
  return (
    <section className="stack">
      <div className="chips">
        {BOOKING_FILTERS.map((s) => (
          <button key={s ?? 'all'} className="chip" aria-pressed={status === s} onClick={() => { setStatus(s); setPage(0); }}>
            {s ? t(`status.${s}`) : t('common.all')}
          </button>
        ))}
      </div>
      {isLoading ? <Spinner /> : error ? <ErrorState error={error} onRetry={refetch} /> : !data || data.items.length === 0 ? (
        <EmptyState title={t('account.noBookings')} text={t('account.noBookingsText')} action={<Link to="/events" className="btn btn-primary">{t('nav.events')}</Link>} />
      ) : (
        <>
          <div className="booking-list" style={{ opacity: isFetching ? 0.6 : 1 }}>
            {data.items.map((b) => (
              <Link key={b.id} to={`/bookings/${b.id}`} className="booking-row">
                <div className="booking-row-main">
                  <b><EventName id={b.eventId} /></b>
                  <span className="faint">{t('booking.reference')} {shortId(b.id)} · {f.dateTime(b.createdAt)}</span>
                </div>
                <span className="muted">{t('account.seatsCount', { n: b.seatIds.length })}</span>
                <b>{f.money(b.totalAmount, b.currency)}</b>
                <StatusBadge status={b.status} />
              </Link>
            ))}
          </div>
          <Pagination page={data} onChange={setPage} />
        </>
      )}
    </section>
  );
}

const PAYMENT_FILTERS: (PaymentStatus | undefined)[] = [undefined, 'COMPLETED', 'FAILED', 'REFUNDED'];

export function PaymentsTable({ items, action }: { items: PaymentResponse[]; action?: (p: PaymentResponse) => React.ReactNode }) {
  const t = useT();
  const f = useFormat();
  const [open, setOpen] = useState<string | null>(null);
  return (
    <div className="table-wrap">
      <table className="table">
        <thead>
          <tr>
            <th>{t('payment.date')}</th><th>{t('payment.event')}</th><th>{t('payment.amount')}</th>
            <th>{t('payment.card')}</th><th>{t('payment.status')}</th><th><span className="sr-only">{t('common.actions')}</span></th>
          </tr>
        </thead>
        <tbody>
          {items.map((p) => (
            <PaymentRow key={p.id} p={p} open={open === p.id} onToggle={() => setOpen(open === p.id ? null : p.id)} action={action?.(p)}
              cells={<>
                <td>{f.dateTime(p.createdAt)}</td>
                <td><Link className="link" to={`/bookings/${p.bookingId}`}><EventName id={p.eventId} /></Link></td>
                <td><b>{f.money(p.amount, p.currency)}</b></td>
                <td className="mono">•••• {p.cardLast4}</td>
                <td><StatusBadge status={p.status} /></td>
              </>}
            />
          ))}
        </tbody>
      </table>
    </div>
  );
}

function PaymentRow({ p, open, onToggle, cells, action }: { p: PaymentResponse; open: boolean; onToggle: () => void; cells: React.ReactNode; action?: React.ReactNode }) {
  const t = useT();
  const f = useFormat();
  const attempts = useAttempts(p.id, open);
  return (
    <>
      <tr>
        {cells}
        <td>
          <div className="row" style={{ ['--gap' as string]: '.4rem', flexWrap: 'nowrap' }}>
            <button className="btn btn-ghost btn-sm" aria-expanded={open} onClick={onToggle}>{t('payment.history')}</button>
            {action}
          </div>
        </td>
      </tr>
      {open && (
        <tr>
          <td colSpan={6}>
            {attempts.isLoading ? <div className="spinner" style={{ width: 20, height: 20 }} /> : (
              <ol className="attempts">
                {attempts.data?.map((a) => (
                  <li key={a.number}>
                    <span className={`badge ${a.outcome === 'SUCCEEDED' ? 'badge-success' : 'badge-danger'}`}>{t(`attempt.${a.type}`)}</span>
                    <span className="muted">{a.provider} · {a.message}</span>
                    <span className="faint">{f.dateTime(a.attemptedAt)}</span>
                  </li>
                ))}
              </ol>
            )}
          </td>
        </tr>
      )}
    </>
  );
}

function PaymentsTab() {
  const t = useT();
  const [status, setStatus] = useState<PaymentStatus>();
  const [page, setPage] = useState(0);
  const { data, isLoading, error, refetch } = usePayments({ status, page, size: 10 });
  return (
    <section className="stack">
      <div className="chips">
        {PAYMENT_FILTERS.map((s) => (
          <button key={s ?? 'all'} className="chip" aria-pressed={status === s} onClick={() => { setStatus(s); setPage(0); }}>
            {s ? t(`status.${s}`) : t('common.all')}
          </button>
        ))}
      </div>
      <p className="field-hint" style={{ margin: 0 }}>🔒 {t('checkout.privacy')}</p>
      {isLoading ? <Spinner /> : error ? <ErrorState error={error} onRetry={refetch} /> : !data || data.items.length === 0 ? (
        <EmptyState icon="💳" title={t('account.noPayments')} />
      ) : (
        <>
          <PaymentsTable items={data.items} />
          <Pagination page={data} onChange={setPage} />
        </>
      )}
    </section>
  );
}

function ProfileTab() {
  const t = useT();
  const f = useFormat();
  const me = useMe();
  const [page, setPage] = useState(0);
  const logins = useLogins(page);
  return (
    <div className="dash-grid">
      <section className="card">
        <h3>{t('account.profile')}</h3>
        {me.isLoading ? <Spinner /> : me.error ? <ErrorState error={me.error} onRetry={me.refetch} /> : me.data && (
          <dl className="kv">
            <div><dt>{t('auth.fullName')}</dt><dd>{me.data.fullName}</dd></div>
            <div><dt>{t('auth.email')}</dt><dd>{me.data.email}</dd></div>
            <div><dt>{t('account.role')}</dt><dd>{t(`role.${me.data.role}`)}</dd></div>
            <div><dt>{t('account.since')}</dt><dd>{f.date(me.data.createdAt)}</dd></div>
          </dl>
        )}
      </section>
      <section className="card">
        <h3>{t('account.logins')}</h3>
        <p className="field-hint">{t('account.loginsHint')}</p>
        {logins.isLoading ? <Spinner /> : logins.error ? <ErrorState error={logins.error} onRetry={logins.refetch} /> : logins.data && logins.data.items.length > 0 ? (
          <>
            <ul className="login-list">
              {logins.data.items.map((l, i) => (
                <li key={i}>
                  <b>{f.dateTime(l.loggedInAt)}</b>
                  <span className="mono faint">{l.ipAddress ?? '—'}</span>
                  <span className="faint ua" title={l.userAgent ?? ''}>{l.userAgent ?? '—'}</span>
                </li>
              ))}
            </ul>
            <Pagination page={logins.data} onChange={setPage} />
          </>
        ) : <p className="muted">{t('account.noLogins')}</p>}
      </section>
    </div>
  );
}
