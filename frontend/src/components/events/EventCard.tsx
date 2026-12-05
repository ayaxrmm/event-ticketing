import { Link } from 'react-router-dom';
import type { EventResponse } from '../../api/types';
import { useT } from '../../i18n/I18nContext';
import { useFormat } from '../../utils/format';
import { StatusBadge } from '../ui/StatusBadge';
import { categoryIcon } from './CategoryIcon';
import { EventArt } from './EventArt';

export function EventCard({ event, index = 0 }: { event: EventResponse; index?: number }) {
  const t = useT();
  const f = useFormat();
  const soldOut = event.status === 'PUBLISHED' && event.availableSeats === 0;
  return (
    <article className="event-card" style={{ animationDelay: `${Math.min(index, 8) * 60}ms` }}>
      <Link to={`/events/${event.id}`} className="event-card-media" tabIndex={-1} aria-hidden="true">
        <EventArt category={event.category} id={event.id} variant="-card" />
        <span className="event-card-date">
          <b>{new Date(event.startsAt).getDate()}</b>
          <small>{f.month(event.startsAt)}</small>
        </span>
        <span className="event-card-cat">{categoryIcon(event.category)} {t(`category.${event.category}`)}</span>
      </Link>
      <div className="event-card-body">
        <h3><Link to={`/events/${event.id}`}>{event.title}</Link></h3>
        <ul className="event-meta">
          <li><span aria-hidden="true">📅</span> {f.date(event.startsAt)} · {f.time(event.startsAt)}</li>
          <li><span aria-hidden="true">📍</span> {event.venue}, {event.city}</li>
        </ul>
        <div className="spread event-card-foot">
          {event.status === 'PUBLISHED' ? (
            <span className={`seats-left ${soldOut ? 'seats-left-none' : event.availableSeats < 20 ? 'seats-left-low' : ''}`}>
              {soldOut ? t('event.soldOut') : t('event.seatsLeft', { n: event.availableSeats })}
            </span>
          ) : (
            <StatusBadge status={event.status} />
          )}
          <Link to={`/events/${event.id}`} className="btn btn-primary btn-sm">
            {event.status === 'PUBLISHED' && !soldOut ? t('event.book') : t('event.details')}
          </Link>
        </div>
      </div>
    </article>
  );
}
