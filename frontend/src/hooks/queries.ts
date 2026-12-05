import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { bookingsApi, type BookingFilter } from '../api/bookings';
import { eventsApi } from '../api/events';
import { identityApi } from '../api/identity';
import { paymentsApi, type PaymentFilter } from '../api/payments';
import type { EventSearchParams } from '../api/types';

/* One place for query keys, so the same request is never sent twice and cache invalidation is easy. */
export const qk = {
  events: (p: EventSearchParams) => ['events', p] as const,
  myEvents: ['events', 'mine'] as const,
  event: (id: number) => ['event', id] as const,
  seats: (id: number) => ['event', id, 'seats'] as const,
  myBookings: (f: BookingFilter) => ['bookings', 'mine', f] as const,
  allBookings: (f: BookingFilter) => ['bookings', 'all', f] as const,
  booking: (id: string) => ['booking', id] as const,
  payments: (f: PaymentFilter) => ['payments', f] as const,
  paymentByBooking: (id: string) => ['payment', 'by-booking', id] as const,
  attempts: (id: string) => ['payment', id, 'attempts'] as const,
  totals: ['payments', 'totals'] as const,
  me: ['me'] as const,
  logins: (page: number) => ['me', 'logins', page] as const,
  users: (page: number) => ['users', page] as const,
};

export const useEvents = (p: EventSearchParams, enabled = true) =>
  useQuery({ queryKey: qk.events(p), queryFn: () => eventsApi.search(p), placeholderData: keepPreviousData, enabled });
export const useMyEvents = () => useQuery({ queryKey: qk.myEvents, queryFn: () => eventsApi.mine() });
export const useEvent = (id: number) => useQuery({ queryKey: qk.event(id), queryFn: () => eventsApi.get(id), enabled: Number.isFinite(id) });
export const useSeats = (id: number, refetchMs?: number) =>
  useQuery({ queryKey: qk.seats(id), queryFn: () => eventsApi.seats(id), enabled: Number.isFinite(id), refetchInterval: refetchMs });

export const useMyBookings = (f: BookingFilter) =>
  useQuery({ queryKey: qk.myBookings(f), queryFn: () => bookingsApi.mine(f), placeholderData: keepPreviousData });
export const useAllBookings = (f: BookingFilter) =>
  useQuery({ queryKey: qk.allBookings(f), queryFn: () => bookingsApi.all(f), placeholderData: keepPreviousData });

/** Polls while the saga is still running (PENDING), stops when the booking is CONFIRMED or CANCELLED. */
export const useBooking = (id: string) =>
  useQuery({
    queryKey: qk.booking(id),
    queryFn: () => bookingsApi.get(id),
    refetchInterval: (q) => (q.state.data?.status === 'PENDING' ? 1200 : false),
  });

export const usePayments = (f: PaymentFilter) =>
  useQuery({ queryKey: qk.payments(f), queryFn: () => paymentsApi.search(f), placeholderData: keepPreviousData });
export const usePaymentByBooking = (bookingId: string, enabled: boolean) =>
  useQuery({ queryKey: qk.paymentByBooking(bookingId), queryFn: () => paymentsApi.byBooking(bookingId), enabled, retry: false });
export const useAttempts = (paymentId: string, enabled = true) =>
  useQuery({ queryKey: qk.attempts(paymentId), queryFn: () => paymentsApi.attempts(paymentId), enabled });
export const usePaymentTotals = () => useQuery({ queryKey: qk.totals, queryFn: paymentsApi.totals });

export const useMe = () => useQuery({ queryKey: qk.me, queryFn: identityApi.me });
export const useLogins = (page: number) =>
  useQuery({ queryKey: qk.logins(page), queryFn: () => identityApi.myLogins(page), placeholderData: keepPreviousData });
export const useUsers = (page: number) =>
  useQuery({ queryKey: qk.users(page), queryFn: () => identityApi.users(page), placeholderData: keepPreviousData });
