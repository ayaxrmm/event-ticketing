import { Link } from 'react-router-dom';
import { EVENT_CATEGORIES } from '../../api/types';
import { useT } from '../../i18n/I18nContext';
import { categoryIcon } from './CategoryIcon';
import { EventArt } from './EventArt';

export function CategoryTiles() {
  const t = useT();
  return (
    <div className="category-tiles">
      {EVENT_CATEGORIES.map((c, i) => (
        <Link key={c} to={`/events?category=${c}`} className="category-tile">
          <EventArt category={c} id={i + 101} variant="-tile" />
          <span>{categoryIcon(c)} {t(`category.${c}`)}</span>
        </Link>
      ))}
    </div>
  );
}
