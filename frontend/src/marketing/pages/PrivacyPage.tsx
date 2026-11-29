import { Link, useLocation } from 'react-router';

import { Badge } from '@/components/ui/display/badge';
import { PageMeta } from '@/marketing/components/PageMeta';

export function PrivacyPage() {
  const { hash } = useLocation();

  return (
    <div className="m-wrap legal">
      <PageMeta
        title="Privacy · SourceRipple"
        description="What SourceRipple stores, and what it never collects."
        path="/privacy"
      />
      <nav className="toc" aria-label="On this page">
        <span className="toc-label">On this page</span>
        <Link
          to={{ pathname: '/privacy', hash: '#what-we-store' }}
          className={hash === '#what-we-store' || !hash ? 'is-active' : undefined}
          aria-current={hash === '#what-we-store' || !hash ? 'true' : undefined}
        >
          What we store
        </Link>
        <Link
          to={{ pathname: '/privacy', hash: '#what-we-dont-do' }}
          className={hash === '#what-we-dont-do' ? 'is-active' : undefined}
          aria-current={hash === '#what-we-dont-do' ? 'true' : undefined}
        >
          What we don&apos;t do
        </Link>
        <Link
          to={{ pathname: '/privacy', hash: '#page-content' }}
          className={hash === '#page-content' ? 'is-active' : undefined}
          aria-current={hash === '#page-content' ? 'true' : undefined}
        >
          Page content we fetch
        </Link>
        <Link
          to={{ pathname: '/privacy', hash: '#retention-and-deletion' }}
          className={hash === '#retention-and-deletion' ? 'is-active' : undefined}
          aria-current={hash === '#retention-and-deletion' ? 'true' : undefined}
        >
          Retention and deletion
        </Link>
        <Link
          to={{ pathname: '/privacy', hash: '#contact' }}
          className={hash === '#contact' ? 'is-active' : undefined}
          aria-current={hash === '#contact' ? 'true' : undefined}
        >
          Contact
        </Link>
        <div className="toc-switch">
          <Link to="/privacy" className="is-on" aria-current="page">
            Privacy
          </Link>
          <Link to="/terms">Terms</Link>
        </div>
      </nav>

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
          Open an issue on GitHub or use the security contact in SECURITY.md for anything sensitive.
        </p>
      </article>
    </div>
  );
}
