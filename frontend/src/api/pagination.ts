import type { Page } from './types';

/*
 * The services return three different page shapes:
 *  - event-service, payment-service: { content, page, size, totalElements, totalPages }
 *  - booking-service (Spring PagedModel): { content, page: { number, size, totalElements, totalPages } }
 *  - identity-service (Spring Page):     { content, number, size, totalElements, totalPages, ... }
 * toPage() turns any of them into one Page<T>, so components never care which service answered.
 */
interface RawPage<T> {
  content?: T[];
  page?: number | { number: number; size: number; totalElements: number; totalPages: number };
  number?: number;
  size?: number;
  totalElements?: number;
  totalPages?: number;
}

export function toPage<T>(raw: RawPage<T>): Page<T> {
  const items = raw.content ?? [];
  if (raw.page !== undefined && typeof raw.page === 'object') {
    return { items, page: raw.page.number, size: raw.page.size, totalElements: raw.page.totalElements, totalPages: raw.page.totalPages };
  }
  return {
    items,
    page: typeof raw.page === 'number' ? raw.page : raw.number ?? 0,
    size: raw.size ?? items.length,
    totalElements: raw.totalElements ?? items.length,
    totalPages: raw.totalPages ?? 1,
  };
}
