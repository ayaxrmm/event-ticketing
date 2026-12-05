import { Link } from 'react-router-dom';

export function Logo() {
  return (
    <Link to="/" className="logo" aria-label="Event Ticketing — home">
      <svg width="34" height="34" viewBox="0 0 64 64" aria-hidden="true">
        <defs>
          <linearGradient id="logo-g" x1="0" y1="0" x2="1" y2="1">
            <stop offset="0" stopColor="#8b5cf6" />
            <stop offset="1" stopColor="#ec4899" />
          </linearGradient>
        </defs>
        <rect width="64" height="64" rx="16" fill="url(#logo-g)" />
        <path d="M18 24a4 4 0 0 0 0-8h28a4 4 0 0 0 0 8v16a4 4 0 0 0 0 8H18a4 4 0 0 0 0-8z" fill="#fff" />
        <path d="M28 20v24" stroke="#8b5cf6" strokeWidth="2.5" strokeDasharray="3 3" />
      </svg>
      <span>Event<b>Ticketing</b></span>
    </Link>
  );
}
