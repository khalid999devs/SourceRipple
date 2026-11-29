import { useMemo } from 'react';
import { Link } from 'react-router';

function generateTicks(cx: number, cy: number, r: number, count: number, major: number): string {
  let d = '';
  for (let i = 0; i < count; i++) {
    const a = (i / count) * Math.PI * 2;
    const len = i % major === 0 ? 12 : 5;
    const x1 = cx + Math.cos(a) * r;
    const y1 = cy + Math.sin(a) * r;
    const x2 = cx + Math.cos(a) * (r + len);
    const y2 = cy + Math.sin(a) * (r + len);
    d += `M${x1.toFixed(1)} ${y1.toFixed(1)}L${x2.toFixed(1)} ${y2.toFixed(1)}`;
  }
  return d;
}

export function CloserSection() {
  const ticksD = useMemo(() => generateTicks(900, 900, 402, 144, 12), []);

  return (
    <section className="closer">
      <div className="haze" aria-hidden="true" />
      <svg className="field" viewBox="0 0 1800 1800" fill="none" aria-hidden="true">
        <g stroke="#2dcbe3" strokeOpacity="0.14">
          <circle cx="900" cy="900" r="160" />
          <circle cx="900" cy="900" r="280" />
          <circle cx="900" cy="900" r="540" />
          <circle cx="900" cy="900" r="700" />
        </g>
        <circle
          cx="900"
          cy="900"
          r="400"
          stroke="#e8ebf1"
          strokeOpacity="0.2"
          strokeDasharray="1 7"
        />
        <path d={ticksD} stroke="#8a92a4" strokeOpacity="0.28" />
        <g stroke="#2dcbe3" strokeWidth="1.5" strokeLinecap="round" strokeOpacity="0.6">
          <circle cx="900" cy="900" r="540" strokeDasharray="200 9999" transform="rotate(196 900 900)" />
          <circle cx="900" cy="900" r="700" strokeDasharray="240 9999" transform="rotate(300 900 900)" />
        </g>
      </svg>
      <div className="m-wrap">
        <h2 className="m-h2">Know what changed, and who it affects.</h2>
        <p className="m-lead">
          Start with one URL. Your first baseline takes under five minutes.
        </p>
        <div className="m-ctas">
          <Link to="/register" className="btn btn-primary btn-lg btn-pill">
            Get started
          </Link>
          <Link to="/login" className="btn btn-secondary btn-lg btn-pill">
            Try the live demo
          </Link>
        </div>
      </div>
    </section>
  );
}
