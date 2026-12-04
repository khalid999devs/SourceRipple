import { Files, Globe, History, Scale, ShieldCheck, Users } from 'lucide-react';

const FACTS = [
  {
    icon: Globe,
    title: 'Any public page or feed',
    text: 'API docs, changelogs, status pages, policies, pricing pages and RSS feeds.',
  },
  {
    icon: ShieldCheck,
    title: 'Safe fetching',
    text: 'Private addresses are blocked, robots.txt is respected, pages are capped at 5 MB and scripts never run.',
  },
  {
    icon: History,
    title: 'Every version kept',
    text: 'Each check stores the extracted sections, so you can see what a page said before and after any change.',
  },
  {
    icon: Users,
    title: 'Roles and teams',
    text: 'Maintainers configure, reviewers triage, admins run the instance. Projects never see each other.',
  },
  {
    icon: Files,
    title: 'One fetch per page',
    text: 'When two projects watch the same page, it is fetched once and both hear about the change.',
  },
  {
    icon: Scale,
    title: 'Open source',
    text: 'Apache-2.0. Run it yourself, or use the public preview instance.',
  },
];

export function CapabilitiesSection() {
  return (
    <section className="facts">
      <div className="m-wrap">
        <h2 className="m-h2">
          Built for the whole review loop.{' '}
          <span className="muted">From the first fetch to the closed impact.</span>
        </h2>
        <ul className="fact-grid">
          {FACTS.map(({ icon: Icon, title, text }) => (
            <li key={title}>
              <Icon className="lucide" aria-hidden="true" />
              <h3 className="m-h3">{title}</h3>
              <p>{text}</p>
            </li>
          ))}
        </ul>
      </div>
    </section>
  );
}
