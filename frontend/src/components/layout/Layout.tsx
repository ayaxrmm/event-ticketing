import { Link, Outlet } from 'react-router-dom';
import { useAuth } from '../../auth/AuthContext';
import { useT } from '../../i18n/I18nContext';
import { Footer } from './Footer';
import { Navbar } from './Navbar';

export function Layout() {
  const { sessionExpired, acknowledgeExpired } = useAuth();
  const t = useT();
  return (
    <>
      <a href="#main" className="skip-link">{t('nav.skip')}</a>
      <Navbar />
      {sessionExpired && (
        <div className="container" style={{ marginTop: '1rem' }}>
          <div className="alert alert-info" role="status">
            <span aria-hidden="true">ℹ</span>
            <div className="spread" style={{ flex: 1 }}>
              <span>{t('auth.expired')}</span>
              <Link to="/login" className="btn btn-secondary btn-sm" onClick={acknowledgeExpired}>{t('nav.login')}</Link>
            </div>
          </div>
        </div>
      )}
      <main id="main">
        <Outlet />
      </main>
      <Footer />
    </>
  );
}
