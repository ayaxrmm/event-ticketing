import type { EventCategory } from '../../api/types';

/*
 * The backend has no event images, so every event gets a generated, purely decorative
 * artwork: colours and motif come from its category, small variations from its id.
 * It is aria-hidden and never pretends to be a real photo.
 */
const PALETTES: Record<EventCategory, [string, string, string]> = {
  CONCERT: ['#1e0b4b', '#7c3aed', '#ec4899'],
  THEATRE: ['#2a0a1f', '#9f1239', '#f59e0b'],
  SPORT: ['#04213a', '#0ea5e9', '#22d3ee'],
  CONFERENCE: ['#0b1a3a', '#4f46e5', '#2dd4bf'],
  OTHER: ['#1a1035', '#a855f7', '#f472b6'],
};

function Motif({ category, seed, gid }: { category: EventCategory; seed: number; gid: string }) {
  const s = (n: number) => ((seed * 9301 + n * 49297) % 233280) / 233280;
  switch (category) {
    case 'CONCERT':
      return (
        <g>
          {[0, 1, 2, 3, 4].map((i) => (
            <polygon key={i} points={`${120 + i * 140},0 ${80 + i * 140 + s(i) * 60},300 ${170 + i * 140 + s(i) * 60},300`} fill={`url(#${gid}-beam)`} opacity={0.35 + s(i + 3) * 0.3} />
          ))}
          <path d="M0 300 Q 40 250 80 285 Q 110 240 150 280 Q 190 235 230 282 Q 270 245 310 280 Q 350 238 390 283 Q 430 248 470 281 Q 510 236 550 280 Q 590 250 640 285 L 640 340 L 0 340Z" fill="#050314" opacity="0.92" />
          {[0, 1, 2, 3, 4, 5].map((i) => (
            <circle key={i} cx={60 + i * 105 + s(i) * 30} cy={250 - s(i + 7) * 40} r="5" fill="#fff" opacity="0.7" />
          ))}
        </g>
      );
    case 'THEATRE':
      return (
        <g>
          <path d="M0 0 H640 V40 Q 560 70 480 40 Q 400 70 320 40 Q 240 70 160 40 Q 80 70 0 40Z" fill="#7f1d1d" opacity="0.9" />
          <path d="M0 0 Q 60 160 30 340 H0Z M640 0 Q 580 160 610 340 H640Z" fill="#9f1239" opacity="0.85" />
          <path d="M0 0 Q 110 170 70 340 H0Z M640 0 Q 530 170 570 340 H640Z" fill="#be123c" opacity="0.6" />
          <ellipse cx="320" cy="300" rx="220" ry="40" fill="#fbbf24" opacity="0.25" />
          <circle cx="320" cy="160" r={60 + s(1) * 20} fill={`url(#${gid}-spot)`} />
        </g>
      );
    case 'SPORT':
      return (
        <g fill="none" stroke="#e0f2fe">
          <ellipse cx="320" cy="300" rx="380" ry="130" strokeOpacity="0.25" strokeWidth="2" />
          <ellipse cx="320" cy="300" rx="300" ry="95" strokeOpacity="0.35" strokeWidth="2" />
          <ellipse cx="320" cy="300" rx="210" ry="62" strokeOpacity="0.5" strokeWidth="3" />
          <line x1="320" y1="238" x2="320" y2="340" strokeOpacity="0.5" strokeWidth="3" />
          <circle cx="320" cy="300" r="28" strokeOpacity="0.5" strokeWidth="3" />
          {[0, 1, 2, 3].map((i) => (
            <circle key={i} cx={80 + i * 160} cy={40 + s(i) * 20} r="14" fill="#fff" fillOpacity="0.8" stroke="none" />
          ))}
        </g>
      );
    case 'CONFERENCE':
      return (
        <g>
          {Array.from({ length: 9 }, (_, i) => (
            <line key={`v${i}`} x1={i * 80} y1="0" x2={i * 80} y2="340" stroke="#a5b4fc" strokeOpacity="0.12" />
          ))}
          {Array.from({ length: 5 }, (_, i) => (
            <line key={`h${i}`} x1="0" y1={i * 80} x2="640" y2={i * 80} stroke="#a5b4fc" strokeOpacity="0.12" />
          ))}
          {[0, 1, 2, 3, 4, 5, 6].map((i) => {
            const x = 60 + i * 85;
            const y = 80 + s(i) * 180;
            const nx = 60 + (i + 1) * 85;
            const ny = 80 + s(i + 1) * 180;
            return (
              <g key={i}>
                {i < 6 && <line x1={x} y1={y} x2={nx} y2={ny} stroke="#5eead4" strokeOpacity="0.55" strokeWidth="2" />}
                <circle cx={x} cy={y} r={7 + s(i + 2) * 6} fill="#5eead4" />
              </g>
            );
          })}
        </g>
      );
    default:
      return (
        <g>
          {[0, 1, 2].map((i) => (
            <circle key={i} cx={140 + i * 190} cy={110 + s(i) * 120} r={70 + s(i + 4) * 50} fill={`url(#${gid}-spot)`} opacity="0.8" />
          ))}
        </g>
      );
  }
}

export function EventArt({ category, id, className, variant = '' }: { category: EventCategory; id: number; className?: string; variant?: string }) {
  const [deep, mid, glow] = PALETTES[category];
  const gid = `art-${id}-${category}${variant}`;
  return (
    <svg className={className} viewBox="0 0 640 340" preserveAspectRatio="xMidYMid slice" aria-hidden="true" focusable="false">
      <defs>
        <linearGradient id={`${gid}-bg`} x1="0" y1="0" x2="1" y2="1">
          <stop offset="0" stopColor={deep} />
          <stop offset="0.6" stopColor={mid} />
          <stop offset="1" stopColor={glow} />
        </linearGradient>
        <linearGradient id={`${gid}-beam`} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#fff" stopOpacity="0.9" />
          <stop offset="1" stopColor={glow} stopOpacity="0" />
        </linearGradient>
        <radialGradient id={`${gid}-spot`}>
          <stop offset="0" stopColor="#fff" stopOpacity="0.85" />
          <stop offset="1" stopColor={glow} stopOpacity="0" />
        </radialGradient>
      </defs>
      <rect width="640" height="340" fill={`url(#${gid}-bg)`} />
      <Motif category={category} seed={id} gid={gid} />
    </svg>
  );
}
