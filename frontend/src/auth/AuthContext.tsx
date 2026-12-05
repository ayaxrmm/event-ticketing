import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';
import { useQueryClient } from '@tanstack/react-query';
import { identityApi } from '../api/identity';
import type { LoginRequest, Role } from '../api/types';
import { decode, tokenStore, type Claims } from './tokenStore';

interface AuthState {
  user: Claims | null;
  isAuthenticated: boolean;
  hasRole: (...roles: Role[]) => boolean;
  login: (body: LoginRequest) => Promise<Claims>;
  logout: () => void;
  /** true right after the server rejected an old token (401) */
  sessionExpired: boolean;
  acknowledgeExpired: () => void;
}

const AuthContext = createContext<AuthState | null>(null);

function readUser(): Claims | null {
  const t = tokenStore.get();
  return t ? decode(t) : null;
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<Claims | null>(readUser);
  const [sessionExpired, setSessionExpired] = useState(false);
  const queryClient = useQueryClient();

  useEffect(
    () =>
      tokenStore.subscribe((reason) => {
        setUser(readUser());
        if (reason !== 'login') queryClient.clear();
        if (reason === 'expired') setSessionExpired(true);
      }),
    [queryClient],
  );

  const login = useCallback(async (body: LoginRequest) => {
    const { accessToken } = await identityApi.login(body);
    tokenStore.set(accessToken);
    setSessionExpired(false);
    return decode(accessToken)!;
  }, []);

  const value = useMemo<AuthState>(
    () => ({
      user,
      isAuthenticated: !!user,
      hasRole: (...roles) => !!user && user.roles.some((r) => roles.includes(r)),
      login,
      logout: () => tokenStore.clear(),
      sessionExpired,
      acknowledgeExpired: () => setSessionExpired(false),
    }),
    [user, login, sessionExpired],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
