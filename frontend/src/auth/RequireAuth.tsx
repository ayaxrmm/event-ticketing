import type { ReactNode } from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import type { Role } from '../api/types';
import { useAuth } from './AuthContext';
import { ErrorState } from '../components/ui/States';
import { useT } from '../i18n/I18nContext';

/** Sends guests to /login (and back afterwards); shows 403 when the role does not fit. */
export function RequireAuth({ roles, children }: { roles?: Role[]; children: ReactNode }) {
  const { isAuthenticated, hasRole } = useAuth();
  const location = useLocation();
  const t = useT();
  if (!isAuthenticated) {
    return <Navigate to="/login" replace state={{ from: location.pathname + location.search }} />;
  }
  if (roles && !hasRole(...roles)) {
    return (
      <div className="container page">
        <ErrorState title={t('auth.forbiddenTitle')} message={t('auth.forbiddenText')} code={403} />
      </div>
    );
  }
  return <>{children}</>;
}
