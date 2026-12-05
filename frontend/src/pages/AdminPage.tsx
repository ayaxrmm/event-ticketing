import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { Link } from 'react-router-dom';
import { identityApi } from '../api/identity';
import { paymentsApi } from '../api/payments';
import type { BookingStatus, PaymentStatus, Role } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import { ConfirmButton } from '../components/ui/ConfirmButton';
import { EventName } from '../components/ui/EventName';
import { Pagination } from '../components/ui/Pagination';
import { StatusBadge } from '../components/ui/StatusBadge';
import { EmptyState, ErrorState, InlineError, Spinner } from '../components/ui/States';
import { Tabs, useTab } from '../components/ui/Tabs';
import { useAllBookings, usePayments, usePaymentTotals, useUsers } from '../hooks/queries';
import { useT } from '../i18n/I18nContext';
import { shortId, useFormat } from '../utils/format';
import { PaymentsTable } from './AccountPage';

const TABS = ['overview', 'payments', 'bookings', 'users'] as const;

export function AdminPage() {
  const t = useT();
  const [tab, setTab] = useTab(TABS, 'overview');
  return (
    <div className="container page">
      <div className="section-head">
        <div>
          <span className="eyebrow">{t('admin.eyebrow')}</span>
          <h1>{t('admin.title')}</h1>
        </div>
      </div>
      <Tabs label={t('admin.title')} value={tab} onChange={setTab} tabs={TABS.map((id) => ({ id, label: t(`admin.tab.${id}`) }))} />
      <div style={{ marginTop: '1.5rem' }} role="tabpanel">
        {tab === 'overview' && <Overview />}
        {tab === 'payments' && <Payments />}
        {tab === 'bookings' && <Bookings />}
        {tab === 'users' && <Users />}
      </div>
    </div>
  );
}

function Overview() {
  const t = useT();
  const f = useFormat();
  const { data, isLoading, error, refetch } = usePaymentTotals();
  if (isLoading) return <Spinner />;
  if (error) return <ErrorState error={error} onRetry={refetch} />;
  const rows = data ?? [];
  const sum = (s: PaymentStatus) => rows.filter((r) => r.status === s).reduce((a, r) => a + Number(r.totalAmount), 0);
  const cnt = (s: PaymentStatus) => rows.filter((r) => r.status === s).reduce((a, r) => a + r.count, 0);
  const currency = rows[0]?.currency ?? 'KZT';
  const all = rows.reduce((a, r) => a + r.count, 0);
  const successRate = all ? Math.round((cnt('COMPLETED') + cnt('REFUNDED')) / all * 100) : 0;
  return (
    <div className="stack" style={{ ['--gap' as string]: '1.5rem' }}>
      <div className="stats">
        <div className="stat"><div className="stat-label">{t('admin.revenue')}</div><div className="stat-value gradient-text">{f.money(sum('COMPLETED'), currency)}</div><div className="stat-sub">{t('admin.payments', { n: cnt('COMPLETED') })}</div></div>
        <div className="stat"><div className="stat-label">{t('status.REFUNDED')}</div><div className="stat-value">{f.money(sum('REFUNDED'), currency)}</div><div className="stat-sub">{t('admin.payments', { n: cnt('REFUNDED') })}</div></div>
        <div className="stat"><div className="stat-label">{t('status.FAILED')}</div><div className="stat-value" style={{ color: 'var(--danger)' }}>{cnt('FAILED')}</div><div className="stat-sub">{t('admin.declined')}</div></div>
        <div className="stat"><div className="stat-label">{t('admin.successRate')}</div><div className="stat-value">{successRate}%</div><div className="progress" style={{ marginTop: '.5rem' }}><span style={{ width: `${successRate}%` }} /></div></div>
      </div>
      <section className="card">
        <h3>{t('admin.byStatus')}</h3>
        <p className="field-hint">{t('admin.byStatusHint')}</p>
        {rows.length === 0 ? <p className="muted">{t('account.noPayments')}</p> : (
          <div className="table-wrap">
            <table className="table">
              <thead><tr><th>{t('payment.status')}</th><th>{t('org.currency')}</th><th>{t('admin.count')}</th><th>{t('admin.sum')}</th></tr></thead>
              <tbody>
                {rows.map((r) => (
                  <tr key={r.status + r.currency}><td><StatusBadge status={r.status} /></td><td>{r.currency}</td><td>{r.count}</td><td><b>{f.money(r.totalAmount, r.currency)}</b></td></tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </div>
  );
}

function Payments() {
  const t = useT();
  const queryClient = useQueryClient();
  const [status, setStatus] = useState<PaymentStatus>();
  const [page, setPage] = useState(0);
  const { data, isLoading, error, refetch } = usePayments({ status, page, size: 10 });
  const refund = useMutation({
    mutationFn: paymentsApi.refund,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['payments'] }),
  });
  return (
    <section className="stack">
      <div className="chips">
        {([undefined, 'COMPLETED', 'FAILED', 'REFUNDED'] as (PaymentStatus | undefined)[]).map((s) => (
          <button key={s ?? 'all'} className="chip" aria-pressed={status === s} onClick={() => { setStatus(s); setPage(0); }}>{s ? t(`status.${s}`) : t('common.all')}</button>
        ))}
      </div>
      <InlineError error={refund.error} />
      {isLoading ? <Spinner /> : error ? <ErrorState error={error} onRetry={refetch} /> : !data || data.items.length === 0 ? <EmptyState icon="💳" title={t('account.noPayments')} /> : (
        <>
          <PaymentsTable
            items={data.items}
            action={(p) => p.status === 'COMPLETED' ? (
              <ConfirmButton small label={t('admin.refund')} question={t('admin.refundConfirm')} busy={refund.isPending && refund.variables === p.id} onConfirm={() => refund.mutate(p.id)} />
            ) : null}
          />
          <Pagination page={data} onChange={setPage} />
        </>
      )}
    </section>
  );
}

function Bookings() {
  const t = useT();
  const f = useFormat();
  const [status, setStatus] = useState<BookingStatus>();
  const [page, setPage] = useState(0);
  const { data, isLoading, error, refetch } = useAllBookings({ status, page, size: 10 });
  return (
    <section className="stack">
      <div className="chips">
        {([undefined, 'CONFIRMED', 'PENDING', 'CANCELLED'] as (BookingStatus | undefined)[]).map((s) => (
          <button key={s ?? 'all'} className="chip" aria-pressed={status === s} onClick={() => { setStatus(s); setPage(0); }}>{s ? t(`status.${s}`) : t('common.all')}</button>
        ))}
      </div>
      {isLoading ? <Spinner /> : error ? <ErrorState error={error} onRetry={refetch} /> : !data || data.items.length === 0 ? <EmptyState title={t('account.noBookings')} /> : (
        <>
          <div className="table-wrap">
            <table className="table">
              <thead><tr><th>{t('booking.reference')}</th><th>{t('payment.event')}</th><th>{t('admin.customer')}</th><th>{t('account.seats')}</th><th>{t('booking.total')}</th><th>{t('payment.status')}</th><th>{t('payment.date')}</th></tr></thead>
              <tbody>
                {data.items.map((b) => (
                  <tr key={b.id}>
                    <td><Link className="link mono" to={`/bookings/${b.id}`}>{shortId(b.id)}</Link></td>
                    <td><EventName id={b.eventId} /></td>
                    <td className="mono faint">{shortId(b.userId)}</td>
                    <td>{b.seatIds.length}</td>
                    <td><b>{f.money(b.totalAmount, b.currency)}</b></td>
                    <td><StatusBadge status={b.status} /></td>
                    <td>{f.dateTime(b.createdAt)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <Pagination page={data} onChange={setPage} />
        </>
      )}
    </section>
  );
}

const ROLES: Role[] = ['CUSTOMER', 'ORGANIZER', 'ADMIN'];

function Users() {
  const t = useT();
  const f = useFormat();
  const { user: me } = useAuth();
  const queryClient = useQueryClient();
  const [page, setPage] = useState(0);
  const { data, isLoading, error, refetch } = useUsers(page);
  const change = useMutation({
    mutationFn: ({ id, role }: { id: string; role: Role }) => identityApi.changeRole(id, role),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['users'] }),
  });
  if (isLoading) return <Spinner />;
  if (error) return <ErrorState error={error} onRetry={refetch} />;
  if (!data || data.items.length === 0) return <EmptyState icon="👤" title={t('admin.noUsers')} />;
  return (
    <section className="stack">
      <p className="field-hint" style={{ margin: 0 }}>{t('admin.rolesHint')}</p>
      <InlineError error={change.error} />
      <div className="table-wrap">
        <table className="table">
          <thead><tr><th>{t('auth.fullName')}</th><th>{t('auth.email')}</th><th>{t('account.since')}</th><th>{t('account.role')}</th></tr></thead>
          <tbody>
            {data.items.map((u) => (
              <tr key={u.id}>
                <td><b>{u.fullName}</b></td>
                <td>{u.email}</td>
                <td>{f.date(u.createdAt)}</td>
                <td>
                  <label className="sr-only" htmlFor={`role-${u.id}`}>{t('account.role')}</label>
                  <select id={`role-${u.id}`} className="select" style={{ minHeight: 36, padding: '.3rem .6rem', width: 'auto' }} value={u.role} disabled={change.isPending || u.id === me?.sub}
                    onChange={(e) => change.mutate({ id: u.id, role: e.target.value as Role })}>
                    {ROLES.map((r) => <option key={r} value={r}>{t(`role.${r}`)}</option>)}
                  </select>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <Pagination page={data} onChange={setPage} />
    </section>
  );
}
