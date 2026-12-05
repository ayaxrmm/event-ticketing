import { http } from './client';
import { toPage } from './pagination';
import type { BookingAcceptedResponse, BookingItemResponse, BookingResponse, BookingStatus, CreateBookingRequest, Page } from './types';

export interface BookingFilter { status?: BookingStatus; eventId?: number; page?: number; size?: number }

export const bookingsApi = {
  create: (body: CreateBookingRequest) => http.post<BookingAcceptedResponse>('/bookings', body).then((r) => r.data),
  mine: (f: BookingFilter = {}): Promise<Page<BookingResponse>> =>
    http.get('/bookings', { params: { page: 0, size: 10, ...f } }).then((r) => toPage<BookingResponse>(r.data)),
  all: (f: BookingFilter = {}): Promise<Page<BookingResponse>> =>
    http.get('/bookings/all', { params: { page: 0, size: 10, ...f } }).then((r) => toPage<BookingResponse>(r.data)),
  get: (id: string) => http.get<BookingResponse>(`/bookings/${id}`).then((r) => r.data),
  items: (id: string) => http.get<BookingItemResponse[]>(`/bookings/${id}/items`).then((r) => r.data),
  cancel: (id: string) => http.post<BookingResponse>(`/bookings/${id}/cancel`).then((r) => r.data),
};
