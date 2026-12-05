import { useSearchParams } from 'react-router-dom';

/** Tabs whose active value lives in the URL (?tab=...), so a reload or a shared link keeps the tab. */
export function useTab<T extends string>(tabs: readonly T[], fallback: T): [T, (t: T) => void] {
  const [params, setParams] = useSearchParams();
  const current = params.get('tab') as T | null;
  const tab = current && tabs.includes(current) ? current : fallback;
  return [tab, (t) => setParams((p) => { const n = new URLSearchParams(p); n.set('tab', t); n.delete('page'); return n; }, { replace: true })];
}

export function Tabs<T extends string>({ tabs, value, onChange, label }: { tabs: { id: T; label: string }[]; value: T; onChange: (t: T) => void; label: string }) {
  return (
    <div className="tabs" role="tablist" aria-label={label}>
      {tabs.map((t) => (
        <button key={t.id} role="tab" className="tab" aria-selected={value === t.id} onClick={() => onChange(t.id)}>
          {t.label}
        </button>
      ))}
    </div>
  );
}
