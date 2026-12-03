import { tickPath } from './ticks';

const TICKS = tickPath(900, 900, 452, 144, 12);

export function HeroSvgField() {
  return (
    <>
      <div className="haze" aria-hidden="true" />
      <svg className="field" viewBox="0 0 1800 1800" fill="none" aria-hidden="true">
        <defs>
          <linearGradient id="hero-ripple" x1="0" y1="0" x2="1" y2="0">
            <stop offset="0" stopColor="var(--grad-from)" />
            <stop offset="1" stopColor="var(--grad-to)" />
          </linearGradient>
        </defs>
        <g stroke="var(--primary)" strokeOpacity="0.14">
          <circle cx="900" cy="900" r="120" />
          <circle cx="900" cy="900" r="220" />
          <circle cx="900" cy="900" r="450" />
          <circle cx="900" cy="900" r="580" />
          <circle cx="900" cy="900" r="720" />
          <circle cx="900" cy="900" r="870" />
        </g>
        <circle
          cx="900"
          cy="900"
          r="330"
          stroke="var(--fg)"
          strokeOpacity="0.2"
          strokeDasharray="1 7"
        />
        <path d={TICKS} stroke="var(--fg-muted)" strokeOpacity="0.28" />
        <g stroke="url(#hero-ripple)" strokeWidth="1.5" strokeLinecap="round" strokeOpacity="0.6">
          <circle
            cx="900"
            cy="900"
            r="580"
            strokeDasharray="233 9999"
            transform="rotate(169 900 900)"
          />
          <circle
            cx="900"
            cy="900"
            r="720"
            strokeDasharray="289 9999"
            transform="rotate(310 900 900)"
          />
          <circle
            cx="900"
            cy="900"
            r="870"
            strokeDasharray="182 9999"
            transform="rotate(240 900 900)"
          />
        </g>
      </svg>
      <svg className="field-nodes" viewBox="0 0 1800 1800" fill="none" aria-hidden="true">
        <g>
          <circle cx="333" cy="779" r="8" stroke="var(--grad-to)" strokeOpacity="0.4" />
          <circle cx="333" cy="779" r="3" fill="var(--grad-to)" />
          <text x="348" y="783">
            payments/parameters
          </text>
        </g>
        <g>
          <circle cx="1541" cy="573" r="8" stroke="var(--grad-to)" strokeOpacity="0.4" />
          <circle cx="1541" cy="573" r="3" fill="var(--grad-to)" />
          <text x="1526" y="577" textAnchor="end">
            nutrition/rate-limits
          </text>
        </g>
        <g>
          <circle cx="1335" cy="784" r="3" fill="var(--fg-subtle)" />
          <text x="1348" y="788">
            feed.xml
          </text>
        </g>
      </svg>
    </>
  );
}
