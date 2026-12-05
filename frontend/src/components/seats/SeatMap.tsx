import { memo } from 'react';
import type { SeatResponse } from '../../api/types';
import { useT } from '../../i18n/I18nContext';
import { useFormat } from '../../utils/format';
import type { SectionModel } from './seatModel';

interface Props {
  sections: SectionModel[];
  selected: Set<number>;
  onToggle: (seat: SeatResponse) => void;
  disabled?: boolean;
  activeSection?: string | null;
}

/** Stage on top, sections below. Each seat is a real button, so the map works with keyboard and screen readers. */
export function SeatMap({ sections, selected, onToggle, disabled, activeSection }: Props) {
  const t = useT();
  return (
    <div className="seatmap" role="group" aria-label={t('seats.mapLabel')}>
      <div className="stage" aria-hidden="true"><span>{t('seats.stage')}</span></div>
      {sections
        .filter((s) => !activeSection || s.name === activeSection)
        .map((section) => (
          <section key={section.name} className="seat-section" style={{ ['--tier' as string]: section.color }}>
            <h4 className="seat-section-title">
              <span className="dot" /> {section.name}
              <small>{t('seats.availableOf', { a: section.available, n: section.total })}</small>
            </h4>
            <div className="seat-rows">
              {section.rows.map((row) => (
                <div key={row.label} className="seat-row">
                  <span className="row-label" aria-hidden="true">{row.label}</span>
                  <div className="seat-row-seats">
                    {row.seats.map((seat) => (
                      <Seat key={seat.id} seat={seat} selected={selected.has(seat.id)} onToggle={onToggle} disabled={disabled} />
                    ))}
                  </div>
                  <span className="row-label" aria-hidden="true">{row.label}</span>
                </div>
              ))}
            </div>
          </section>
        ))}
    </div>
  );
}

const Seat = memo(function Seat({ seat, selected, onToggle, disabled }: { seat: SeatResponse; selected: boolean; onToggle: (s: SeatResponse) => void; disabled?: boolean }) {
  const t = useT();
  const f = useFormat();
  const taken = seat.status !== 'AVAILABLE';
  const state = taken ? t(`status.${seat.status}`) : selected ? t('seats.selected') : t('status.AVAILABLE');
  return (
    <button
      type="button"
      className={`seat ${taken ? 'seat-taken' : ''} ${selected ? 'seat-selected' : ''}`}
      disabled={taken || disabled}
      aria-pressed={selected}
      aria-label={`${seat.section}, ${t('seats.row')} ${seat.row}, ${t('seats.seat')} ${seat.number}, ${f.money(seat.price, seat.currency)}, ${state}`}
      title={`${seat.label} · ${f.money(seat.price, seat.currency)}`}
      onClick={() => onToggle(seat)}
    >
      <span aria-hidden="true">{seat.number}</span>
    </button>
  );
});

export function SeatLegend({ sections, active, onSelect }: { sections: SectionModel[]; active: string | null; onSelect: (s: string | null) => void }) {
  const t = useT();
  const f = useFormat();
  return (
    <div className="seat-legend">
      <div className="chips" role="group" aria-label={t('seats.filterSections')}>
        <button className="chip" aria-pressed={active === null} onClick={() => onSelect(null)}>{t('common.all')}</button>
        {sections.map((s) => (
          <button key={s.name} className="chip chip-tier" style={{ ['--tier' as string]: s.color }} aria-pressed={active === s.name} onClick={() => onSelect(s.name)}>
            <span className="dot" /> {s.name} · {f.money(s.price, s.currency)}
          </button>
        ))}
      </div>
      <ul className="legend-keys">
        <li><span className="seat seat-demo" /> {t('status.AVAILABLE')}</li>
        <li><span className="seat seat-demo seat-selected" /> {t('seats.selected')}</li>
        <li><span className="seat seat-demo seat-taken" /> {t('seats.taken')}</li>
      </ul>
    </div>
  );
}
