import { Link } from 'react-router-dom';
import { EmptyState } from '../components/ui/States';
import { useT } from '../i18n/I18nContext';

export function NotFoundPage() {
  const t = useT();
  return (
    <div className="container page">
      <EmptyState icon="🧭" title={t('error.notFoundTitle')} text={t('error.404')} action={<Link to="/" className="btn btn-primary">{t('common.home')}</Link>} />
    </div>
  );
}
