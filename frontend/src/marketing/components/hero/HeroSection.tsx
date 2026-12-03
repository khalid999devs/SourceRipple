import { Activity, ArrowRight, BookOpen, History, Rss, Scale, Tag } from 'lucide-react';
import { Link } from 'react-router';

import { Badge } from '@/components/ui/display/badge';
import { Button } from '@/components/ui/form/button';
import inboxDesktop from '@/marketing/assets/inbox-desktop.webp';
import inboxPhone from '@/marketing/assets/inbox-phone.webp';
import { CTA_CLASS } from '@/marketing/components/cta';

import { HeroSvgField } from './HeroSvgField';

const KINDS = [
  { label: 'API docs', icon: BookOpen },
  { label: 'Changelogs', icon: History },
  { label: 'Status pages', icon: Activity },
  { label: 'Policies', icon: Scale },
  { label: 'Pricing pages', icon: Tag },
  { label: 'RSS feeds', icon: Rss },
];

const INBOX_ALT =
  'The SourceRipple Impact Inbox: two new impacts on payments/parameters, with the diff from customer_id to customer_reference';

export function HeroSection() {
  return (
    <section className="hero">
      <div className="m-wrap">
        <div className="hero-copy">
          <Link to="/register" className="announce">
            <Badge variant="tag" className="h-[24px] rounded-full px-[9px] text-foreground">
              Public preview
            </Badge>
            <span>Open source · Agent-ready</span>
            <ArrowRight className="lucide" aria-hidden="true" />
          </Link>
          <h1 className="m-h1">Know which projects a web change touches.</h1>
          <p className="m-lead">
            Watch the docs and pages your code relies on. See the exact section that changed, and
            every project that depends on it.
          </p>
          <div className="m-ctas">
            <Button asChild variant="gradient" size="xl" shape="pill" className={CTA_CLASS}>
              <Link to="/register">Get started</Link>
            </Button>
          </div>
        </div>

        <div className="stage">
          <HeroSvgField />

          <div className="m-frame shot">
            <div className="m-frame-bar">
              <i />
              <i />
              <i />
              <span className="m-frame-url">app.sourceripple.dev/inbox</span>
            </div>
            <div className="shot-view">
              <img
                src={inboxDesktop}
                width={1200}
                height={750}
                alt={INBOX_ALT}
                loading="eager"
                decoding="async"
              />
            </div>
          </div>

          <div className="phone">
            <img
              src={inboxPhone}
              width={300}
              height={649}
              alt={INBOX_ALT}
              loading="lazy"
              decoding="async"
            />
          </div>
        </div>

        <div className="kinds">
          <p>Watches any public page or feed</p>
          <ul>
            {KINDS.map(({ label, icon: Icon }) => (
              <li key={label}>
                <Icon className="lucide" aria-hidden="true" />
                {label}
              </li>
            ))}
          </ul>
        </div>
      </div>
    </section>
  );
}
