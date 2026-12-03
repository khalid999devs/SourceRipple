import { Link } from 'react-router';

import { Button } from '@/components/ui/form/button';
import { CTA_CLASS } from '@/marketing/components/cta';

import { HeroStage } from './HeroStage';

const PEOPLE = [
  { initials: 'KH', size: 56, x: -458, y: 42 },
  { initials: 'AJ', size: 48, x: -640, y: 148 },
  { initials: 'IM', size: 62, x: -420, y: 252 },
  { initials: 'RS', size: 48, x: 410, y: 28 },
  { initials: 'NA', size: 58, x: 566, y: 82 },
  { initials: 'ZH', size: 40, x: 350, y: 184 },
  { initials: 'ML', size: 64, x: 436, y: 252 },
];

const BUBBLES = [
  { text: 'payments/parameters changed', x: -572, y: 168, side: 'left' },
  { text: '• • •', x: -344, y: 264, side: 'left' },
  { text: 'Checkout is affected, on it', x: 570, y: 132, side: 'right' },
] as const;

export function HeroSection() {
  return (
    <section className="hero">
      <div className="hero-top">
        <div className="hero-crowd" aria-hidden="true">
          {PEOPLE.map((person) => (
            <span
              key={person.initials}
              className="hav is-float"
              style={{
                left: `calc(50% + ${person.x}px)`,
                top: person.y,
                width: person.size,
                height: person.size,
              }}
            >
              {person.initials}
            </span>
          ))}
          {BUBBLES.map((bubble) => (
            <span
              key={bubble.text}
              className={`hbubble${bubble.text.startsWith('•') ? 'is-typing' : ''}`}
              style={
                bubble.side === 'left'
                  ? { left: `calc(50% + ${bubble.x}px)`, top: bubble.y }
                  : { right: `calc(50% - ${bubble.x}px)`, top: bubble.y }
              }
            >
              {bubble.text}
            </span>
          ))}
        </div>

        <div className="hero-copy">
          <span className="eyebrow">
            <i />
            Open source · agent-ready
          </span>
          <h1 className="hero-h1">
            Know which projects <br />a web change touches
          </h1>
          <p className="m-lead">
            Watch the docs and pages your code relies on. See the exact section{' '}
            <br className="hero-br" />
            that changed, and every project that depends on it.
          </p>
          <div className="m-ctas">
            <Button asChild variant="gradient" size="xl" shape="pill" className={CTA_CLASS}>
              <Link to="/register">Get started</Link>
            </Button>
            <Button asChild variant="outline" size="xl" shape="pill" className={CTA_CLASS}>
              <Link to={{ pathname: '/', hash: '#how' }}>See how it works</Link>
            </Button>
          </div>
        </div>
      </div>

      <div className="hero-stage-wrap">
        <HeroStage />
      </div>
    </section>
  );
}
