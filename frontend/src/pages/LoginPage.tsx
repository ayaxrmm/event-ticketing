import { useState, type FormEvent } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';
import { AuthShell } from '../components/layout/AuthShell';
import { TextField } from '../components/ui/Field';
import { InlineError } from '../components/ui/States';
import { useT } from '../i18n/I18nContext';
import type { Role } from '../api/types';

/* Demo users seeded by identity-service V2__seed_demo_users.sql (also listed in the README). */
const DEMO: { role: Role; email: string; password: string }[] = [
  { role: 'CUSTOMER', email: 'customer@ticketing.kz', password: 'Customer123!' },
  { role: 'ORGANIZER', email: 'organizer@ticketing.kz', password: 'Organizer123!' },
  { role: 'ADMIN', email: 'admin@ticketing.kz', password: 'Admin123!' },
];

export function homeFor(roles: Role[]) {
  if (roles.includes('ADMIN')) return '/admin';
  if (roles.includes('ORGANIZER')) return '/organizer';
  return '/events';
}

export function LoginPage() {
  const t = useT();
  const { login } = useAuth();
  const navigate = useNavigate();
  const from = (useLocation().state as { from?: string } | null)?.from;
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<unknown>();
  const [busy, setBusy] = useState(false);

  async function submit(e: FormEvent) {
    e.preventDefault();
    setBusy(true);
    setError(undefined);
    try {
      const claims = await login({ email, password });
      navigate(from ?? homeFor(claims.roles), { replace: true });
    } catch (err) {
      setError(err);
    } finally {
      setBusy(false);
    }
  }

  return (
    <AuthShell title={t('auth.loginTitle')} subtitle={t('auth.loginSubtitle')}>
      <form className="stack" onSubmit={submit}>
        <TextField label={t('auth.email')} type="email" autoComplete="email" value={email} onChange={(e) => setEmail(e.target.value)} required />
        <TextField label={t('auth.password')} type="password" autoComplete="current-password" value={password} onChange={(e) => setPassword(e.target.value)} required />
        <InlineError error={error} />
        <button className="btn btn-primary btn-lg btn-block" disabled={busy}>{busy ? t('common.working') : t('nav.login')}</button>
      </form>
      <p className="muted" style={{ textAlign: 'center', margin: 0 }}>
        {t('auth.noAccount')} <Link to="/register" className="link">{t('nav.register')}</Link>
      </p>
      <div className="demo-box">
        <span className="field-hint">{t('auth.demo')}</span>
        <div className="chips">
          {DEMO.map((d) => (
            <button key={d.role} type="button" className="chip" onClick={() => { setEmail(d.email); setPassword(d.password); }}>
              {t(`role.${d.role}`)}
            </button>
          ))}
        </div>
      </div>
    </AuthShell>
  );
}
