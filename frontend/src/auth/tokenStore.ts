import type { Role } from '../api/types';

/*
 * Keeps the JWT in localStorage and lets the app react when it changes or expires.
 * The token is only decoded (never verified) here: the gateway and every service verify it.
 */
const KEY = 'et.token';
type Listener = (reason: 'login' | 'logout' | 'expired') => void;
const listeners = new Set<Listener>();

export interface Claims { sub: string; email: string; roles: Role[]; exp: number }

export function decode(token: string): Claims | null {
  try {
    const part = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
    const json = decodeURIComponent(
      atob(part).split('').map((c) => '%' + c.charCodeAt(0).toString(16).padStart(2, '0')).join(''),
    );
    const c = JSON.parse(json);
    return { sub: c.sub, email: c.email, roles: c.roles ?? [], exp: c.exp };
  } catch {
    return null;
  }
}

function isValid(token: string | null): token is string {
  const c = token ? decode(token) : null;
  return !!c && c.exp * 1000 > Date.now();
}

export const tokenStore = {
  get(): string | null {
    const t = localStorage.getItem(KEY);
    return isValid(t) ? t : null;
  },
  set(token: string) {
    localStorage.setItem(KEY, token);
    listeners.forEach((l) => l('login'));
  },
  clear() {
    localStorage.removeItem(KEY);
    listeners.forEach((l) => l('logout'));
  },
  expire() {
    if (!localStorage.getItem(KEY)) return;
    localStorage.removeItem(KEY);
    listeners.forEach((l) => l('expired'));
  },
  subscribe(l: Listener) {
    listeners.add(l);
    return () => { listeners.delete(l); };
  },
};
