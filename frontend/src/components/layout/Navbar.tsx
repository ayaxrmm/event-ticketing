import { useEffect, useState } from 'react';
import { NavLink, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../../auth/AuthContext';
import { useT } from '../../i18n/I18nContext';
import { LanguageSwitcher } from './LanguageSwitcher';
import { Logo } from './Logo';

export function Navbar() {
  const { isAuthenticated, user, hasRole, logout } = useAuth();
  const t = useT();
  const [open, setOpen] = useState(false);
  const location = useLocation();
  const navigate = useNavigate();

  useEffect(() => setOpen(false), [location.pathname]);

  const links = [
    { to: '/events', label: t('nav.events'), show: true },
    { to: '/account', label: t('nav.myTickets'), show: hasRole('CUSTOMER', 'ADMIN') },
    { to: '/organizer', label: t('nav.organizer'), show: hasRole('ORGANIZER', 'ADMIN') },
    { to: '/admin', label: t('nav.admin'), show: hasRole('ADMIN') },
  ].filter((l) => l.show);

  return (
    <header className="navbar">
      <div className="container navbar-inner">
        <Logo />
        <button
          className="burger"
          aria-label={t('nav.menu')}
          aria-expanded={open}
          aria-controls="main-nav"
          onClick={() => setOpen((o) => !o)}
        >
          <span /><span /><span />
        </button>
        <nav id="main-nav" className={`nav ${open ? 'nav-open' : ''}`} aria-label={t('nav.main')}>
          <ul className="nav-links">
            {links.map((l) => (
              <li key={l.to}><NavLink to={l.to}>{l.label}</NavLink></li>
            ))}
          </ul>
          <div className="nav-actions">
            <LanguageSwitcher />
            {isAuthenticated ? (
              <>
                <span className="nav-user" title={user?.email}>
                  <span className="avatar" aria-hidden="true">{user?.email.charAt(0).toUpperCase()}</span>
                  <span className="nav-user-text">
                    <span>{user?.email}</span>
                    <small>{user?.roles.map((r) => t(`role.${r}`)).join(', ')}</small>
                  </span>
                </span>
                <button className="btn btn-ghost btn-sm" onClick={() => { logout(); navigate('/'); }}>{t('nav.logout')}</button>
              </>
            ) : (
              <>
                <NavLink to="/login" className="btn btn-ghost btn-sm">{t('nav.login')}</NavLink>
                <NavLink to="/register" className="btn btn-primary btn-sm">{t('nav.register')}</NavLink>
              </>
            )}
          </div>
        </nav>
      </div>
    </header>
  );
}
