import type { Page } from '../../api/types';
import { useT } from '../../i18n/I18nContext';

export function Pagination({ page, onChange }: { page: Page<unknown>; onChange: (p: number) => void }) {
  const t = useT();
  if (page.totalPages <= 1) return null;
  return (
    <nav className="pagination" aria-label={t('common.pagination')}>
      <button className="btn btn-secondary btn-sm" disabled={page.page === 0} onClick={() => onChange(page.page - 1)}>
        ← {t('common.prev')}
      </button>
      <span className="muted">{t('common.pageOf', { page: page.page + 1, total: page.totalPages })}</span>
      <button className="btn btn-secondary btn-sm" disabled={page.page + 1 >= page.totalPages} onClick={() => onChange(page.page + 1)}>
        {t('common.next')} →
      </button>
    </nav>
  );
}
