import { http } from './client';
import { toPage } from './pagination';
import type { AddSeatsRequest, EventRequest, EventResponse, EventSearchParams, Page, SeatResponse } from './types';

/** Drops empty filters, so the backend Specification skips them. */
function clean<T extends object>(params: T): Partial<T> {
  return Object.fromEntries(Object.entries(params).filter(([, v]) => v !== undefined && v !== '' && v !== null)) as Partial<T>;
}

export const eventsApi = {
  search: (params: EventSearchParams): Promise<Page<EventResponse>> =>
    http.get('/events', { params: clean(params) }).then((r) => toPage<EventResponse>(r.data)),
  mine: (page = 0, size = 50): Promise<Page<EventResponse>> =>
    http.get('/events/mine', { params: { page, size, sort: 'id,desc' } }).then((r) => toPage<EventResponse>(r.data)),
  get: (id: number) => http.get<EventResponse>(`/events/${id}`).then((r) => r.data),
  seats: (id: number) => http.get<SeatResponse[]>(`/events/${id}/seats`).then((r) => r.data),
  create: (body: EventRequest) => http.post<EventResponse>('/events', body).then((r) => r.data),
  update: (id: number, body: EventRequest) => http.put<EventResponse>(`/events/${id}`, body).then((r) => r.data),
  publish: (id: number) => http.post<EventResponse>(`/events/${id}/publish`).then((r) => r.data),
  cancel: (id: number) => http.delete<void>(`/events/${id}`).then(() => undefined),
  addSeats: (id: number, body: AddSeatsRequest) => http.post<SeatResponse[]>(`/events/${id}/seats`, body).then((r) => r.data),
};
