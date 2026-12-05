import { http } from './client';
import { toPage } from './pagination';
import type { Page, PaymentAttemptResponse, PaymentResponse, PaymentStatus, PaymentTotalsResponse } from './types';

export interface PaymentFilter { status?: PaymentStatus; bookingId?: string; page?: number; size?: number }

export const paymentsApi = {
  search: (f: PaymentFilter = {}): Promise<Page<PaymentResponse>> =>
    http.get('/payments', { params: { page: 0, size: 10, ...f } }).then((r) => toPage<PaymentResponse>(r.data)),
  byBooking: (bookingId: string) => http.get<PaymentResponse>(`/payments/by-booking/${bookingId}`).then((r) => r.data),
  attempts: (id: string) => http.get<PaymentAttemptResponse[]>(`/payments/${id}/attempts`).then((r) => r.data),
  refund: (id: string) => http.post<PaymentResponse>(`/payments/${id}/refund`).then((r) => r.data),
  totals: () => http.get<PaymentTotalsResponse[]>('/payments/totals').then((r) => r.data),
};
