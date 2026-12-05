import { useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { ApiError } from '../api/errors';
import { identityApi } from '../api/identity';
import { useAuth } from '../auth/AuthContext';
import { AuthShell } from '../components/layout/AuthShell';
import { TextField } from '../components/ui/Field';
import { InlineError } from '../components/ui/States';
import { useT } from '../i18n/I18nContext';

export function RegisterPage() {
  const t = useT();
  const { login } = useAuth();
  const navigate = useNavigate();
  const [form, setForm] = useState({ fullName: '', email: '', password: '' });
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [error, setError] = useState<unknown>();
  const [busy, setBusy] = useState(false);

  const set = (k: keyof typeof form) => (e: React.ChangeEvent<HTMLInputElement>) => setForm({ ...form, [k]: e.target.value });

  function validate() {
    const e: Record<string, string> = {};
    if (!form.fullName.trim()) e.fullName = t('form.required');
    if (!/^\S+@\S+\.\S+$/.test(form.email)) e.email = t('form.email');
    if (form.password.length < 8 || form.password.length > 72) e.password = t('form.password');
    setErrors(e);
    return Object.keys(e).length === 0;
  }

  async function submit(e: FormEvent) {
    e.preventDefault();
    if (!validate()) return;
    setBusy(true);
    setError(undefined);
    try {
      await identityApi.register(form);
      await login({ email: form.email, password: form.password });
      navigate('/events', { replace: true });
    } catch (err) {
      if (err instanceof ApiError && Object.keys(err.fieldErrors).length) setErrors(err.fieldErrors);
      setError(err);
    } finally {
      setBusy(false);
    }
  }

  return (
    <AuthShell title={t('auth.registerTitle')} subtitle={t('auth.registerSubtitle')}>
      <form className="stack" onSubmit={submit} noValidate>
        <TextField label={t('auth.fullName')} autoComplete="name" value={form.fullName} onChange={set('fullName')} error={errors.fullName} required />
        <TextField label={t('auth.email')} type="email" autoComplete="email" value={form.email} onChange={set('email')} error={errors.email} required />
        <TextField label={t('auth.password')} type="password" autoComplete="new-password" value={form.password} onChange={set('password')} error={errors.password} hint={t('form.password')} required />
        <InlineError error={error} />
        <button className="btn btn-primary btn-lg btn-block" disabled={busy}>{busy ? t('common.working') : t('auth.createAccount')}</button>
      </form>
      <p className="muted" style={{ textAlign: 'center', margin: 0 }}>
        {t('auth.haveAccount')} <Link to="/login" className="link">{t('nav.login')}</Link>
      </p>
    </AuthShell>
  );
}
