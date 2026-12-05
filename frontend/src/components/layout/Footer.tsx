import { useT } from '../../i18n/I18nContext';
import { Logo } from './Logo';

export function Footer() {
  const t = useT();
  return (
    <footer className="footer">
      <div className="container footer-inner">
        <div className="stack" style={{ ['--gap' as string]: '0.5rem' }}>
          <Logo />
          <p className="faint">{t('footer.tagline')}</p>
        </div>
        <p className="faint">{t('footer.stack')}</p>
      </div>
    </footer>
  );
}
