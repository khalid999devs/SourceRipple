import { Link } from 'react-router';
import {
  Activity,
  ArrowRight,
  BookOpen,
  History,
  Rss,
  Scale,
  Tag,
} from 'lucide-react';
import { HeroSvgField } from './HeroSvgField';
import { HeroInboxPreview } from './HeroInboxPreview';
import { PhoneInboxPreview } from './PhoneInboxPreview';

export function HeroSection() {
  return (
    <section className="hero">
      <div className="m-wrap">
        <div className="hero-copy">
          <Link to="/register" className="announce">
            <span className="tag">Public preview</span>
            <span>Open source · Agent-ready</span>
            <ArrowRight className="lucide" aria-hidden="true" />
          </Link>
          <h1 className="m-h1">Know which projects a web change touches.</h1>
          <p className="m-lead">
            Watch the docs and pages your code relies on. See the exact section
            that changed, and every project that depends on it.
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
              <HeroInboxPreview />
            </div>
          </div>

          <div className="phone">
            <PhoneInboxPreview />
          </div>
        </div>

        <div className="kinds">
          <p>Watches any public page or feed</p>
          <ul>
            <li>
              <BookOpen className="lucide" aria-hidden="true" />
              API docs
            </li>
            <li>
              <History className="lucide" aria-hidden="true" />
              Changelogs
            </li>
            <li>
              <Activity className="lucide" aria-hidden="true" />
              Status pages
            </li>
            <li>
              <Scale className="lucide" aria-hidden="true" />
              Policies
            </li>
            <li>
              <Tag className="lucide" aria-hidden="true" />
              Pricing pages
            </li>
            <li>
              <Rss className="lucide" aria-hidden="true" />
              RSS feeds
            </li>
          </ul>
        </div>
      </div>
    </section>
  );
}
