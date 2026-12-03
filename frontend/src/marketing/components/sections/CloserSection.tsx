import { Link } from 'react-router';

import { Button } from '@/components/ui/form/button';
import { CTA_CLASS } from '@/marketing/components/cta';
import { tickPath } from '@/marketing/components/hero/ticks';

const TICKS = tickPath(900, 900, 402, 144, 12);

export function CloserSection() {
  return (
    <section className="closer">
      <div className="haze" aria-hidden="true" />
      <svg className="field" viewBox="0 0 1800 1800" fill="none" aria-hidden="true">
        <defs>
          <linearGradient id="closer-ripple" x1="0" y1="0" x2="1" y2="0">
            <stop offset="0" stopColor="var(--grad-from)" />
            <stop offset="1" stopColor="var(--grad-to)" />
          </linearGradient>
        </defs>
        <g stroke="var(--primary)" strokeOpacity="0.14">
          <circle cx="900" cy="900" r="160" />
          <circle cx="900" cy="900" r="280" />
          <circle cx="900" cy="900" r="540" />
          <circle cx="900" cy="900" r="700" />
        </g>
        <circle
          cx="900"
          cy="900"
          r="400"
          stroke="var(--fg)"
          strokeOpacity="0.2"
          strokeDasharray="1 7"
        />
        <path d={TICKS} stroke="var(--fg-muted)" strokeOpacity="0.28" />
        <g stroke="url(#closer-ripple)" strokeWidth="1.5" strokeLinecap="round" strokeOpacity="0.6">
          <circle
            cx="900"
            cy="900"
            r="540"
            strokeDasharray="200 9999"
            transform="rotate(196 900 900)"
          />
          <circle
            cx="900"
            cy="900"
            r="700"
            strokeDasharray="240 9999"
            transform="rotate(300 900 900)"
          />
        </g>
      </svg>
      <div className="m-wrap">
        <h2 className="m-h2">Know what changed, and who it affects.</h2>
        <p className="m-lead">Start with one URL. Your first baseline takes under five minutes.</p>
        <div className="m-ctas">
          <Button asChild variant="gradient" size="xl" shape="pill" className={CTA_CLASS}>
            <Link to="/register">Get started</Link>
          </Button>
        </div>
      </div>
    </section>
  );
}
