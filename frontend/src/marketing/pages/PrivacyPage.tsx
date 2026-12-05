import { Link } from 'react-router';

import { Badge } from '@/components/ui/display/badge';
import { LegalToc } from '@/marketing/components/legal/LegalToc';
import { PageMeta } from '@/marketing/components/PageMeta';

const SECTIONS = [
  { id: 'what-we-store', label: 'What we store' },
  { id: 'what-we-dont-do', label: "What we don't do" },
  { id: 'page-content', label: 'Page content we fetch' },
  { id: 'retention-and-deletion', label: 'Retention and deletion' },
  { id: 'contact', label: 'Contact' },
];

export function PrivacyPage() {
  return (
    <div className="m-wrap legal">
      <PageMeta
        title="Privacy · SourceRipple"
        description="What SourceRipple stores, and what it never collects."
        path="/privacy"
      />
      <LegalToc path="/privacy" sections={SECTIONS} />

      <article className="doc">
        <h1>Privacy</h1>
        <div className="draft">
          <Badge variant="amber" className="before:content-none">
            DRAFT
          </Badge>
          Last updated 29 Nov 2026
        </div>

        <h2 id="what-we-store">What we store</h2>
        <p>We keep only what the product needs to work:</p>
        <ul>
          <li>
            <strong>Your account:</strong> email, display name and a BCrypt hash of your password.
            We never see or log the password itself.
          </li>
          <li>
            <strong>What you monitor:</strong> the URLs you watch and the text extracted from those
            pages.
          </li>
          <li>
            <strong>Your work in the app:</strong> projects, dependencies, impact reviews and notes.
          </li>
        </ul>

        <h2 id="what-we-dont-do">What we don&apos;t do</h2>
        <p>
          No ads, no tracking cookies and no analytics sent to third parties. The only cookie is
          your session, and it is HttpOnly. We don&apos;t store passwords for the sites you monitor.
        </p>

        <h2 id="page-content">Page content we fetch</h2>
        <p>
          SourceRipple fetches public pages as{' '}
          <span className="mono text-[14px]">SourceRippleBot</span> and honors robots.txt. Page text
          is treated as data, never as instructions, and is shown to you as plain text.
        </p>

        <h2 id="retention-and-deletion">Retention and deletion</h2>
        <p>
          We keep the last 10 versions of each monitored page. Evidence for detected changes is kept
          with the change. Ask us to delete your account and we will.
        </p>

        <h2 id="contact">Contact</h2>
        <p>
          Email us from the{' '}
          <Link to="/contact" className="link">
            contact page
          </Link>{' '}
          to ask about your data or to have your account deleted.
        </p>
      </article>
    </div>
  );
}
