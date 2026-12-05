import { http } from './client';
import { toPage } from './pagination';
import type { LoginHistoryResponse, LoginRequest, Page, RegisterRequest, Role, TokenResponse, UserResponse } from './types';

export const identityApi = {
  login: (body: LoginRequest) => http.post<TokenResponse>('/auth/login', body).then((r) => r.data),
  register: (body: RegisterRequest) => http.post<UserResponse>('/auth/register', body).then((r) => r.data),
  me: () => http.get<UserResponse>('/users/me').then((r) => r.data),
  myLogins: (page = 0, size = 10): Promise<Page<LoginHistoryResponse>> =>
    http.get('/users/me/logins', { params: { page, size, sort: 'loggedInAt,desc' } }).then((r) => toPage<LoginHistoryResponse>(r.data)),
  users: (page = 0, size = 20): Promise<Page<UserResponse>> =>
    http.get('/users', { params: { page, size } }).then((r) => toPage<UserResponse>(r.data)),
  changeRole: (id: string, role: Role) => http.put<UserResponse>(`/users/${id}/role`, { role }).then((r) => r.data),
};
