import axios from 'axios';
import { ApiError, toApiError } from './errors';
import { tokenStore } from '../auth/tokenStore';

/*
 * The one HTTP client of the app. All calls go to the gateway under /api/v1
 * (in dev the Vite server proxies /api to the gateway, see vite.config.ts).
 *  - request interceptor: adds "Authorization: Bearer <jwt>"
 *  - response interceptor: turns every failure into ApiError; a 401 on a protected call logs the user out
 */
export const http = axios.create({
  baseURL: '/api/v1',
  timeout: 15000,
  headers: { 'Content-Type': 'application/json' },
});

http.interceptors.request.use((config) => {
  const token = tokenStore.get();
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

http.interceptors.response.use(
  (response) => {
    // without a backend behind /api (e.g. a static deploy) the host answers with HTML, not JSON
    const type = String(response.headers['content-type'] ?? '');
    if (response.status !== 204 && response.data !== '' && !type.includes('json')) {
      return Promise.reject(new ApiError("Cannot reach the server. Check that the backend is running.", 0, {}, undefined, 'error.0'));
    }
    return response;
  },
  (error) => {
    const apiError = toApiError(error);
    const url: string = error?.config?.url ?? '';
    if (apiError.isUnauthorized && !url.startsWith('/auth/')) {
      tokenStore.expire();
    }
    return Promise.reject(apiError);
  },
);
