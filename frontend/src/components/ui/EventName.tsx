import { useEvent } from '../../hooks/queries';

/** Event title for a list row. React Query shares one request per event id across all rows. */
export function EventName({ id }: { id: number }) {
  const { data } = useEvent(id);
  return <>{data?.title ?? `#${id}`}</>;
}
