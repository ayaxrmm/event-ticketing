import type { BookingStatus, EventStatus, PaymentStatus, SeatStatus } from '../../api/types';
import { useT } from '../../i18n/I18nContext';
import type { MessageKey } from '../../i18n/en';

type AnyStatus = BookingStatus | EventStatus | PaymentStatus | SeatStatus;

const TONE: Record<AnyStatus, string> = {
  PENDING: 'badge-warning',
  CONFIRMED: 'badge-success',
  COMPLETED: 'badge-success',
  PUBLISHED: 'badge-success',
  AVAILABLE: 'badge-success',
  CANCELLED: 'badge-danger',
  FAILED: 'badge-danger',
  SOLD: 'badge-danger',
  REFUNDED: 'badge-info',
  HELD: 'badge-warning',
  DRAFT: 'badge-neutral',
};

export function StatusBadge({ status }: { status: AnyStatus }) {
  const t = useT();
  return <span className={`badge ${TONE[status]}`}>{t(`status.${status}` as MessageKey)}</span>;
}
