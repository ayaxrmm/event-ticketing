import type { SeatResponse } from '../../api/types';

export const MAX_SEATS_PER_BOOKING = 10; // event-service: app.event.max-seats-per-booking

const TIER_COLORS = ['#ec4899', '#a855f7', '#6366f1', '#0ea5e9', '#2dd4bf', '#f59e0b'];

export interface SectionModel {
  name: string;
  price: number;
  currency: string;
  color: string;
  rows: { label: string; seats: SeatResponse[] }[];
  available: number;
  total: number;
}

/** Groups the flat seat list into sections (most expensive first, closest to the stage) and rows. */
export function buildSections(seats: SeatResponse[]): SectionModel[] {
  const bySection = new Map<string, SeatResponse[]>();
  for (const seat of seats) {
    const list = bySection.get(seat.section) ?? [];
    list.push(seat);
    bySection.set(seat.section, list);
  }
  const sections = [...bySection.entries()].map(([name, list]) => {
    const rowsMap = new Map<string, SeatResponse[]>();
    for (const s of list) rowsMap.set(s.row, [...(rowsMap.get(s.row) ?? []), s]);
    const rows = [...rowsMap.entries()]
      .sort(([a], [b]) => a.localeCompare(b))
      .map(([label, rowSeats]) => ({ label, seats: rowSeats.sort((a, b) => a.number - b.number) }));
    return {
      name,
      price: Math.max(...list.map((s) => Number(s.price))),
      currency: list[0].currency,
      color: '',
      rows,
      available: list.filter((s) => s.status === 'AVAILABLE').length,
      total: list.length,
    };
  });
  sections.sort((a, b) => b.price - a.price);
  sections.forEach((s, i) => (s.color = TIER_COLORS[i % TIER_COLORS.length]));
  return sections;
}

export function seatStats(seats: SeatResponse[]) {
  const sold = seats.filter((s) => s.status === 'SOLD').length;
  const held = seats.filter((s) => s.status === 'HELD').length;
  return { total: seats.length, sold, held, available: seats.length - sold - held };
}
