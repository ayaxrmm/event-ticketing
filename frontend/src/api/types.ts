// DTOs exactly as the backend returns them (see each service's web/dto package).

export type Role = 'CUSTOMER' | 'ORGANIZER' | 'ADMIN';
export type EventCategory = 'CONCERT' | 'THEATRE' | 'SPORT' | 'CONFERENCE' | 'OTHER';
export type EventStatus = 'DRAFT' | 'PUBLISHED' | 'CANCELLED';
export type SeatStatus = 'AVAILABLE' | 'HELD' | 'SOLD';
export type BookingStatus = 'PENDING' | 'CONFIRMED' | 'CANCELLED';
export type PaymentStatus = 'PENDING' | 'COMPLETED' | 'FAILED' | 'REFUNDED';

export const EVENT_CATEGORIES: EventCategory[] = ['CONCERT', 'THEATRE', 'SPORT', 'CONFERENCE', 'OTHER'];

/* identity-service */
export interface TokenResponse { accessToken: string; tokenType: string; expiresIn: number }
export interface LoginRequest { email: string; password: string }
export interface RegisterRequest { email: string; password: string; fullName: string }
export interface UserResponse { id: string; email: string; fullName: string; role: Role; createdAt: string }
export interface LoginHistoryResponse { loggedInAt: string; ipAddress: string | null; userAgent: string | null }

/* event-service */
export interface EventResponse {
  id: number;
  title: string;
  description: string | null;
  category: EventCategory;
  venue: string;
  city: string;
  startsAt: string;
  endsAt: string;
  status: EventStatus;
  organizerId: string;
  availableSeats: number;
}
export interface EventRequest {
  title: string;
  description: string;
  category: EventCategory;
  venue: string;
  city: string;
  startsAt: string;
  endsAt: string;
}
export interface SeatResponse {
  id: number;
  section: string;
  row: string;
  number: number;
  label: string;
  price: number;
  currency: string;
  status: SeatStatus;
}
export interface AddSeatsRequest { section: string; rows: number; seatsPerRow: number; price: number; currency: string }
export interface EventSearchParams {
  q?: string;
  city?: string;
  category?: EventCategory;
  status?: EventStatus;
  page?: number;
  size?: number;
}

/* booking-service */
export interface CreateBookingRequest { eventId: number; seatIds: number[]; paymentToken: string }
export interface BookingAcceptedResponse { id: string; status: BookingStatus }
export interface BookingResponse {
  id: string;
  userId: string;
  eventId: number;
  seatIds: number[];
  totalAmount: number;
  currency: string;
  status: BookingStatus;
  paymentId: string | null;
  cancellationReason: string | null;
  createdAt: string;
  updatedAt: string;
}
export interface BookingItemResponse { id: number; seatId: number; price: number }

/* payment-service */
export interface PaymentResponse {
  id: string;
  bookingId: string;
  userId: string;
  eventId: number;
  amount: number;
  currency: string;
  cardLast4: string;
  status: PaymentStatus;
  failureReason: string | null;
  createdAt: string;
  updatedAt: string;
}
export interface PaymentAttemptResponse {
  number: number;
  type: 'CHARGE' | 'REFUND';
  outcome: 'SUCCEEDED' | 'DECLINED';
  provider: string;
  message: string | null;
  attemptedAt: string;
}
export interface PaymentTotalsResponse { status: PaymentStatus; currency: string; count: number; totalAmount: number }

/** One page in the same shape for every service (see pagination.ts). */
export interface Page<T> {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}
