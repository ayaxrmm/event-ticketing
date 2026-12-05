import { Link } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';
import { CategoryTiles } from '../components/events/CategoryTiles';
import { EventArt } from '../components/events/EventArt';
import { EventCard } from '../components/events/EventCard';
import { EmptyState, ErrorState, SkeletonGrid } from '../components/ui/States';
import { useEvents } from '../hooks/queries';
import { useT } from '../i18n/I18nContext';
import { useFormat } from '../utils/format';

export function HomePage() {
  const { isAuthenticated } = useAuth();
  const t = useT();
  return (
    <>
      {isAuthenticated ? <FeaturedHero /> : <GuestHero />}
      <div className="container">
        <section style={{ marginTop: '3.5rem' }} aria-labelledby="how">
          <div className="section-head">
            <div>
              <span className="eyebrow">{t('home.howEyebrow')}</span>
              <h2 id="how">{t('home.howTitle')}</h2>
            </div>
          </div>
          <div className="feature-grid">
            {(['1', '2', '3', '4'] as const).map((n, i) => (
              <div className="feature" key={n} style={{ animation: `fade-up .5s ${i * 80}ms both` }}>
                <div className="feature-icon" aria-hidden="true">{['🎫', '🪑', '💳', '✅'][i]}</div>
                <h3>{t(`home.step${n}Title`)}</h3>
                <p>{t(`home.step${n}Text`)}</p>
              </div>
            ))}
          </div>
        </section>

        <section style={{ marginTop: '3.5rem' }} aria-labelledby="cats">
          <div className="section-head">
            <div>
              <span className="eyebrow">{t('home.catEyebrow')}</span>
              <h2 id="cats">{t('home.catTitle')}</h2>
            </div>
          </div>
          <CategoryTiles />
        </section>

        {isAuthenticated && <UpcomingSection />}
      </div>
    </>
  );
}

function GuestHero() {
  const t = useT();
  return (
    <section className="hero">
      <div className="hero-art"><EventArt category="CONCERT" id={7} variant="-hero" /></div>
      <div className="container">
        <div className="hero-inner">
          <span className="eyebrow">{t('home.eyebrow')}</span>
          <h1>{t('home.title1')} <span className="gradient-text">{t('home.title2')}</span></h1>
          <p className="hero-lead">{t('home.lead')}</p>
          <div className="row">
            <Link to="/register" className="btn btn-primary btn-lg">{t('home.ctaRegister')}</Link>
            <Link to="/login" className="btn btn-secondary btn-lg">{t('nav.login')}</Link>
          </div>
          <p className="faint" style={{ margin: 0, fontSize: 'var(--fs-sm)' }}>{t('home.guestNote')}</p>
        </div>
      </div>
    </section>
  );
}

function FeaturedHero() {
  const t = useT();
  const f = useFormat();
  const { data, isLoading } = useEvents({ status: 'PUBLISHED', size: 1, page: 0 });
  const event = data?.items[0];
  if (isLoading) return <div className="hero"><div className="container"><div className="hero-inner"><div className="skeleton" style={{ height: 260 }} /></div></div></div>;
  if (!event) return <GuestHeroForUser />;
  return (
    <section className="hero" aria-labelledby="featured">
      <div className="hero-art"><EventArt category={event.category} id={event.id} variant="-hero" /></div>
      <div className="container">
        <div className="hero-inner">
          <span className="eyebrow">{t('home.featured')} · {t(`category.${event.category}`)}</span>
          <h1 id="featured">{event.title}</h1>
          {event.description && <p className="hero-lead">{event.description}</p>}
          <div className="hero-meta">
            <span>📅 {f.date(event.startsAt)} · {f.time(event.startsAt)}–{f.time(event.endsAt)}</span>
            <span>📍 {event.venue}, {event.city}</span>
          </div>
          <div className="hero-stats">
            <div className="hero-stat"><b>{event.availableSeats}</b><span>{t('home.seatsLeftLabel')}</span></div>
            <Link to={`/events/${event.id}`} className="btn btn-primary btn-lg">{t('home.getTicket')}</Link>
          </div>
        </div>
      </div>
    </section>
  );
}

function GuestHeroForUser() {
  const t = useT();
  return (
    <section className="hero">
      <div className="hero-art"><EventArt category="OTHER" id={3} variant="-hero" /></div>
      <div className="container">
        <div className="hero-inner">
          <h1>{t('home.title1')} <span className="gradient-text">{t('home.title2')}</span></h1>
          <p className="hero-lead">{t('home.noEventsYet')}</p>
          <div className="row"><Link to="/events" className="btn btn-primary btn-lg">{t('nav.events')}</Link></div>
        </div>
      </div>
    </section>
  );
}

function UpcomingSection() {
  const t = useT();
  const { data, isLoading, error, refetch } = useEvents({ status: 'PUBLISHED', size: 6, page: 0 });
  return (
    <section style={{ marginTop: '3.5rem' }} aria-labelledby="upcoming">
      <div className="section-head">
        <div>
          <span className="eyebrow">{t('home.upcomingEyebrow')}</span>
          <h2 id="upcoming">{t('home.upcomingTitle')}</h2>
        </div>
        <Link to="/events" className="btn btn-secondary btn-sm">{t('home.viewAll')} →</Link>
      </div>
      {isLoading ? <SkeletonGrid count={3} /> : error ? <ErrorState error={error} onRetry={refetch} /> : data && data.items.length > 0 ? (
        <div className="grid">{data.items.map((e, i) => <EventCard key={e.id} event={e} index={i} />)}</div>
      ) : (
        <EmptyState title={t('events.emptyTitle')} text={t('events.emptyText')} />
      )}
    </section>
  );
}
