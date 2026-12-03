import { ArrowRight, FileDiff, Globe, Inbox, Network, type LucideIcon } from 'lucide-react';
import type { ReactNode } from 'react';
import { Link, type To } from 'react-router';

import { DiffPanel, MapPanel, TriageTiles, WatchInput } from './BentoArt';

interface CardProps {
  className: string;
  icon: LucideIcon;
  title: string;
  text: string;
  more: { label: string; to: To };
  children: ReactNode;
}

function Card({ className, icon: Icon, title, text, more, children }: CardProps) {
  return (
    <article className={`bcard ${className}`}>
      {children}
      <div className="bcopy">
        <Icon className="bico" strokeWidth={1.5} aria-hidden="true" />
        <h3>{title}</h3>
        <p>{text}</p>
        <Link to={more.to} className="bmore">
          {more.label}
          <ArrowRight aria-hidden="true" />
        </Link>
      </div>
    </article>
  );
}

const HOW = { pathname: '/', hash: '#how' };

export function BentoSection() {
  return (
    <section className="m-section bento-section" id="product">
      <div className="m-wrap">
        <h2 className="m-h2">Built for the whole review loop</h2>
        <p className="m-text bento-sub">
          From the first fetch to a resolved impact, every step keeps its evidence.
        </p>

        <div className="bgrid">
          <Card
            className="is-diff"
            icon={FileDiff}
            title="Section-level diffs"
            text="Each section is hashed on its own, so you read the one line that changed instead of forty."
            more={{ label: 'See how it works', to: HOW }}
          >
            <div className="bdots" />
            <div className="bglow is-violet" />
            <DiffPanel />
          </Card>

          <Card
            className="is-watch"
            icon={Globe}
            title="Watch any public page"
            text="API docs, changelogs, status pages and feeds. Fetched safely, on your schedule."
            more={{ label: 'Add a watch', to: '/register' }}
          >
            <div className="bglow is-violet" />
            <div className="bglow is-blue" />
            <WatchInput />
          </Card>

          <Card
            className="is-triage"
            icon={Inbox}
            title="Impact triage"
            text="Every flagged project gets a status, a note and a full history."
            more={{ label: 'Open the inbox', to: '/register' }}
          >
            <div className="bglow is-violet" />
            <TriageTiles />
          </Card>

          <div className="bcard is-accent">
            <svg
              viewBox="0 0 360 230"
              preserveAspectRatio="xMaxYMin slice"
              fill="none"
              aria-hidden="true"
            >
              <circle cx="300" cy="40" r="130" stroke="rgb(255 255 255 / 14%)" strokeWidth="22" />
              <circle cx="300" cy="40" r="72" stroke="rgb(255 255 255 / 14%)" strokeWidth="16" />
              <circle cx="300" cy="40" r="24" fill="rgb(255 255 255 / 16%)" />
            </svg>
            <p>
              One change,
              <br />
              every ripple
            </p>
          </div>

          <Card
            className="is-map"
            icon={Network}
            title="Dependency mapping"
            text="Say once which service relies on which section. Every change after that knows who to tell."
            more={{ label: 'Map a dependency', to: '/register' }}
          >
            <div className="blines" />
            <div className="bglow is-blue" />
            <MapPanel />
          </Card>
        </div>
      </div>
    </section>
  );
}
