import { useMutation, useQueryClient } from '@tanstack/react-query';
import { Link, useParams } from 'react-router-dom';
import { bookingsApi } from '../api/bookings';
import type { BookingResponse, PaymentResponse } from '../api/types';
import { EventArt } from '../components/events/EventArt';
import { ConfirmButton } from '../components/ui/ConfirmButton';
import { StatusBadge } from '../components/ui/StatusBadge';
import { ErrorState, InlineError, Spinner } from '../components/ui/States';
import { qk, useAttempts, useBooking, useEvent, usePaymentByBooking, useSeats } from '../hooks/queries';
import { useT } from '../i18n/I18nContext';
import type { MessageKey } from '../i18n/en';
import { shortId, useFormat } from '../utils/format';

export function BookingPage() {
  const id = useParams().id!;
  const t = useT();
  const f = useFormat();
  const queryClient = useQueryClient();
  const booking = useBooking(id);
  const b = booking.data;
  const event = useEvent(b?.eventId ?? NaN);
  const seats = useSeats(b?.eventId ?? NaN);
  const payment = usePaymentByBooking(id, !!b && b.status !== 'PENDING');

  const cancel = useMutation({
    mutationFn: () => bookingsApi.cancel(id),
    onSuccess: (updated) => {
      queryClient.setQueryData(qk.booking(id), updated);
      queryClient.invalidateQueries({ queryKey: ['bookings'] });
      // the refund happens asynchronously in payment-service: refresh the payment a bit later
      setTimeout(() => queryClient.invalidateQueries({ queryKey: ['payment'] }), 1500);
    },
  });

  if (booking.isLoading) return <div className="container page"><Spinner /></div>;
  if (booking.error || !b) return <div className="container page"><ErrorState error={booking.error} onRetry={booking.refetch} /></div>;

  const seatLabels = b.seatIds.map((sid) => seats.data?.find((s) => s.id === sid)?.label ?? `#${sid}`);

  return (
    <div className="container page booking-page">
      <Link to="/account" className="btn btn-ghost btn-sm" style={{ marginBottom: '1rem' }}>← {t('booking.back')}</Link>
      <div className="spread" style={{ marginBottom: '1.5rem' }}>
        <div>
          <span className="eyebrow">{t('booking.reference')} {shortId(b.id)}</span>
          <h1 style={{ margin: 0 }}>{t(`booking.headline.${b.status}` as MessageKey)}</h1>
        </div>
        <StatusBadge status={b.status} />
      </div>

      <SagaTimeline booking={b} payment={payment.data} />

      <div className="booking-grid">
        <article className={`ticket ticket-${b.status.toLowerCase()}`} aria-label={t('booking.ticket')}>
          <div className="ticket-art">{event.data && <EventArt category={event.data.category} id={event.data.id} variant="-ticket" />}</div>
          <div className="ticket-body">
            <h2>{event.data?.title ?? '…'}</h2>
            {event.data && <p className="muted">📅 {f.date(event.data.startsAt)} · {f.time(event.data.startsAt)}<br />📍 {event.data.venue}, {event.data.city}</p>}
            <div className="ticket-seats">
              {seatLabels.map((l) => <span key={l} className="seat-tag">{l}</span>)}
            </div>
            <div className="ticket-divider" aria-hidden="true" />
            <dl className="kv">
              <div><dt>{t('booking.total')}</dt><dd>{f.money(b.totalAmount, b.currency)}</dd></div>
              <div><dt>{t('booking.created')}</dt><dd>{f.dateTime(b.createdAt)}</dd></div>
              <div><dt>{t('booking.reference')}</dt><dd className="mono">{b.id}</dd></div>
              {b.cancellationReason && <div><dt>{t('booking.reason')}</dt><dd>{t(reasonKey(b.cancellationReason))}</dd></div>}
            </dl>
          </div>
        </article>

        <div className="stack">
          <PaymentCard payment={payment.data} loading={payment.isLoading && b.status !== 'PENDING'} error={payment.error} pending={b.status === 'PENDING'} />
          {b.status === 'CONFIRMED' && (
            <section className="card stack">
              <h3 style={{ margin: 0 }}>{t('booking.cancelTitle')}</h3>
              <p className="muted" style={{ margin: 0 }}>{t('booking.cancelText')}</p>
              <InlineError error={cancel.error} />
              <ConfirmButton label={t('booking.cancel')} question={t('booking.cancelConfirm')} busy={cancel.isPending} onConfirm={() => cancel.mutate()} />
            </section>
          )}
          {b.status === 'CANCELLED' && event.data?.status === 'PUBLISHED' && (
            <Link to={`/events/${b.eventId}`} className="btn btn-primary">{t('booking.tryAgain')}</Link>
          )}
        </div>
      </div>
    </div>
  );
}

function reasonKey(reason: string): MessageKey {
  const known = ['PAYMENT_FAILED', 'SEATS_HOLD_FAILED', 'CUSTOMER_CANCELLED', 'PAYMENT_AMOUNT_MISMATCH', 'LATE_PAYMENT_COMPENSATION', 'COMPENSATION'];
  return (known.includes(reason) ? `reason.${reason}` : 'reason.OTHER') as MessageKey;
}

/** The saga as the user sees it: each step lights up as the services answer over Kafka. */
function SagaTimeline({ booking, payment }: { booking: BookingResponse; payment?: PaymentResponse }) {
  const t = useT();
  const failedAt =
    booking.status !== 'CANCELLED' ? null
      : booking.cancellationReason === 'SEATS_HOLD_FAILED' ? 1
      : booking.cancellationReason === 'CUSTOMER_CANCELLED' ? null
      : 2;
  const reached = booking.status === 'CONFIRMED' || booking.cancellationReason === 'CUSTOMER_CANCELLED' ? 4 : booking.status === 'PENDING' ? 1 : failedAt ?? 4;
  const steps: MessageKey[] = ['saga.created', 'saga.seats', 'saga.payment', 'saga.confirmed'];
  return (
    <ol className="saga" aria-label={t('saga.label')}>
      {steps.map((key, i) => {
        const state = failedAt === i ? 'failed' : i < reached ? 'done' : i === reached && booking.status === 'PENDING' ? 'active' : 'todo';
        return (
          <li key={key} className={`saga-step saga-${state}`}>
            <span className="saga-dot" aria-hidden="true">{state === 'done' ? '✓' : state === 'failed' ? '✕' : i + 1}</span>
            <span className="saga-label">{t(key)}</span>
            <span className="sr-only">{t(`saga.state.${state}` as MessageKey)}</span>
          </li>
        );
      })}
      {payment?.status === 'REFUNDED' && (
        <li className="saga-step saga-done saga-extra"><span className="saga-dot" aria-hidden="true">↺</span><span className="saga-label">{t('saga.refunded')}</span></li>
      )}
    </ol>
  );
}

function PaymentCard({ payment, loading, error, pending }: { payment?: PaymentResponse; loading: boolean; error: unknown; pending: boolean }) {
  const t = useT();
  const f = useFormat();
  const attempts = useAttempts(payment?.id ?? '', !!payment);
  return (
    <section className="card stack" aria-labelledby="pay-title">
      <div className="spread">
        <h3 id="pay-title" style={{ margin: 0 }}>{t('payment.title')}</h3>
        {payment && <StatusBadge status={payment.status} />}
      </div>
      {pending ? (
        <div className="row"><div className="spinner" style={{ width: 22, height: 22 }} /><span className="muted">{t('payment.processing')}</span></div>
      ) : loading ? (
        <div className="spinner" />
      ) : payment ? (
        <>
          <dl className="kv">
            <div><dt>{t('payment.amount')}</dt><dd>{f.money(payment.amount, payment.currency)}</dd></div>
            <div><dt>{t('payment.card')}</dt><dd className="mono">•••• {payment.cardLast4}</dd></div>
            {payment.failureReason && <div><dt>{t('payment.reason')}</dt><dd>{payment.failureReason}</dd></div>}
          </dl>
          {attempts.data && attempts.data.length > 0 && (
            <ol className="attempts">
              {attempts.data.map((a) => (
                <li key={a.number}>
                  <span className={`badge ${a.outcome === 'SUCCEEDED' ? 'badge-success' : 'badge-danger'}`}>{t(`attempt.${a.type}`)}</span>
                  <span className="muted">{a.message}</span>
                  <span className="faint">{f.dateTime(a.attemptedAt)}</span>
                </li>
              ))}
            </ol>
          )}
        </>
      ) : error ? (
        <p className="muted" style={{ margin: 0 }}>{t('payment.none')}</p>
      ) : null}
    </section>
  );
}
