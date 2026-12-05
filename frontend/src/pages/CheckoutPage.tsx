import { useMemo, useState, type FormEvent } from 'react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { bookingsApi } from '../api/bookings';
import { EventArt } from '../components/events/EventArt';
import { TextField } from '../components/ui/Field';
import { EmptyState, ErrorState, InlineError, Spinner } from '../components/ui/States';
import { useEvent, useSeats } from '../hooks/queries';
import { useT } from '../i18n/I18nContext';
import { useFormat } from '../utils/format';

/* Test cards of the stub payment provider (payment-service, app.payment.declined-cards). */
const TEST_CARDS = [
  { number: '4242424242424242', key: 'checkout.cardOk' as const },
  { number: '4000000000000002', key: 'checkout.cardDeclined' as const },
];

const groupCard = (v: string) => v.replace(/\D/g, '').slice(0, 19).replace(/(.{4})/g, '$1 ').trim();

export function CheckoutPage() {
  const t = useT();
  const f = useFormat();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [params] = useSearchParams();
  const eventId = Number(params.get('event'));
  const seatIds = useMemo(() => (params.get('seats') ?? '').split(',').map(Number).filter((n) => n > 0), [params]);

  const event = useEvent(eventId);
  const seats = useSeats(eventId);
  const [card, setCard] = useState('');
  const [cardError, setCardError] = useState<string>();

  const chosen = (seats.data ?? []).filter((s) => seatIds.includes(s.id));
  const unavailable = chosen.filter((s) => s.status !== 'AVAILABLE');
  const total = chosen.reduce((sum, s) => sum + Number(s.price), 0);
  const currency = chosen[0]?.currency ?? 'KZT';

  const book = useMutation({
    mutationFn: () => bookingsApi.create({ eventId, seatIds, paymentToken: card.replace(/\s/g, '') }),
    onSuccess: (res) => {
      queryClient.invalidateQueries({ queryKey: ['bookings'] });
      queryClient.invalidateQueries({ queryKey: ['event', eventId] });
      navigate(`/bookings/${res.id}`, { replace: true });
    },
  });

  function submit(e: FormEvent) {
    e.preventDefault();
    const digits = card.replace(/\s/g, '');
    if (!/^\d{12,19}$/.test(digits)) { setCardError(t('checkout.cardInvalid')); return; }
    setCardError(undefined);
    book.mutate();
  }

  if (!eventId || seatIds.length === 0) {
    return <div className="container page"><EmptyState title={t('checkout.emptyTitle')} text={t('checkout.emptyText')} action={<Link to="/events" className="btn btn-primary">{t('nav.events')}</Link>} /></div>;
  }
  if (event.isLoading || seats.isLoading) return <div className="container page"><Spinner /></div>;
  if (event.error || seats.error) return <div className="container page"><ErrorState error={event.error ?? seats.error} onRetry={() => { event.refetch(); seats.refetch(); }} /></div>;

  return (
    <div className="container page">
      <Link to={`/events/${eventId}`} className="btn btn-ghost btn-sm" style={{ marginBottom: '1rem' }}>← {t('checkout.backToSeats')}</Link>
      <h1>{t('checkout.title')}</h1>
      <div className="checkout">
        <section className="card checkout-summary" aria-labelledby="order">
          <div className="checkout-art"><EventArt category={event.data!.category} id={event.data!.id} variant="-co" /></div>
          <h2 id="order" style={{ fontSize: 'var(--fs-xl)', marginTop: '1rem' }}>{event.data!.title}</h2>
          <p className="muted">📅 {f.date(event.data!.startsAt)} · {f.time(event.data!.startsAt)}<br />📍 {event.data!.venue}, {event.data!.city}</p>
          <ul className="selection-list">
            {chosen.map((s) => (
              <li key={s.id}>
                <span><b>{s.section}</b> · {t('seats.row')} {s.row}, {t('seats.seat')} {s.number}</span>
                <span>{f.money(s.price, s.currency)}</span>
              </li>
            ))}
          </ul>
          <div className="checkout-lines">
            <div className="spread"><span className="muted">{t('checkout.tickets', { n: chosen.length })}</span><span>{f.money(total, currency)}</span></div>
            <div className="spread"><span className="muted">{t('checkout.fees')}</span><span>{f.money(0, currency)}</span></div>
          </div>
          <div className="total-line"><span className="muted">{t('checkout.total')}</span><b>{f.money(total, currency)}</b></div>
        </section>

        <form className="card stack" onSubmit={submit} noValidate aria-labelledby="pay">
          <h2 id="pay" style={{ fontSize: 'var(--fs-xl)', margin: 0 }}>{t('checkout.payment')}</h2>
          {unavailable.length > 0 && (
            <div className="alert alert-error" role="alert"><span aria-hidden="true">⚠</span>{t('checkout.seatsGone', { seats: unavailable.map((s) => s.label).join(', ') })}</div>
          )}
          <div className="card-preview" aria-hidden="true">
            <div className="spread"><span className="chip-icon" /><span className="faint">DEMO</span></div>
            <div className="card-preview-number mono">{groupCard(card) || '•••• •••• •••• ••••'}</div>
          </div>
          <TextField
            label={t('checkout.cardNumber')}
            inputMode="numeric"
            autoComplete="off"
            placeholder="4242 4242 4242 4242"
            value={groupCard(card)}
            onChange={(e) => setCard(e.target.value)}
            error={cardError}
            hint={t('checkout.cardHint')}
            required
          />
          <div className="stack" style={{ ['--gap' as string]: '.5rem' }}>
            <span className="field-hint">{t('checkout.testCards')}</span>
            <div className="chips">
              {TEST_CARDS.map((c) => (
                <button type="button" key={c.number} className="chip" onClick={() => { setCard(c.number); setCardError(undefined); }}>
                  {groupCard(c.number)} · {t(c.key)}
                </button>
              ))}
            </div>
          </div>
          <div className="alert alert-info"><span aria-hidden="true">🔒</span>{t('checkout.privacy')}</div>
          <InlineError error={book.error} />
          <button className="btn btn-primary btn-lg btn-block" disabled={book.isPending || unavailable.length > 0 || chosen.length === 0}>
            {book.isPending ? t('checkout.processing') : t('checkout.pay', { amount: f.money(total, currency) })}
          </button>
        </form>
      </div>
    </div>
  );
}
