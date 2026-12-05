import type { ReactNode } from 'react';
import { EventArt } from '../events/EventArt';

export function AuthShell({ title, subtitle, children }: { title: string; subtitle: string; children: ReactNode }) {
  return (
    <div className="auth-shell container page">
      <div className="auth-visual" aria-hidden="true">
        <EventArt category="CONCERT" id={42} variant="-auth" />
      </div>
      <section className="card auth-card stack">
        <div>
          <h1 style={{ fontSize: 'var(--fs-2xl)' }}>{title}</h1>
          <p className="muted" style={{ margin: 0 }}>{subtitle}</p>
        </div>
        {children}
      </section>
    </div>
  );
}
