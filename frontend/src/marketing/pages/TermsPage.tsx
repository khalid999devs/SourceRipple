import { Link, useLocation } from 'react-router';

import { Badge } from '@/components/ui/display/badge';
import { PageMeta } from '@/marketing/components/PageMeta';

export function TermsPage() {
  const { hash } = useLocation();

  return (
    <div className="m-wrap legal">
      <PageMeta
        title="Terms · SourceRipple"
        description="Acceptable use and public preview terms for SourceRipple."
        path="/terms"
      />
      <nav className="toc" aria-label="On this page">
        <span className="toc-label">On this page</span>
        <Link
          to={{ pathname: '/terms', hash: '#acceptance' }}
          className={hash === '#acceptance' || !hash ? 'is-active' : undefined}
          aria-current={hash === '#acceptance' || !hash ? 'true' : undefined}
        >
          Acceptance of terms
        </Link>
        <Link
          to={{ pathname: '/terms', hash: '#acceptable-use' }}
          className={hash === '#acceptable-use' ? 'is-active' : undefined}
          aria-current={hash === '#acceptable-use' ? 'true' : undefined}
        >
          Acceptable use
        </Link>
        <Link
          to={{ pathname: '/terms', hash: '#public-preview' }}
          className={hash === '#public-preview' ? 'is-active' : undefined}
          aria-current={hash === '#public-preview' ? 'true' : undefined}
        >
          Public preview &amp; SLA
        </Link>
        <Link
          to={{ pathname: '/terms', hash: '#intellectual-property' }}
          className={hash === '#intellectual-property' ? 'is-active' : undefined}
          aria-current={hash === '#intellectual-property' ? 'true' : undefined}
        >
          Intellectual property
        </Link>
        <Link
          to={{ pathname: '/terms', hash: '#termination' }}
          className={hash === '#termination' ? 'is-active' : undefined}
          aria-current={hash === '#termination' ? 'true' : undefined}
        >
          Termination
        </Link>
        <Link
          to={{ pathname: '/terms', hash: '#contact' }}
          className={hash === '#contact' ? 'is-active' : undefined}
          aria-current={hash === '#contact' ? 'true' : undefined}
        >
          Contact
        </Link>
        <div className="toc-switch">
          <Link to="/privacy">Privacy</Link>
          <Link to="/terms" className="is-on" aria-current="page">
            Terms
          </Link>
        </div>
      </nav>

      <article className="doc">
        <h1>Terms</h1>
        <div className="draft">
          <Badge variant="amber" className="before:content-none">
            DRAFT
          </Badge>
          Last updated 29 Nov 2026
        </div>

        <h2 id="acceptance">Acceptance of terms</h2>
        <p>
          By creating an account or using SourceRipple, you agree to these terms. These terms govern
          your access to and use of our web dependency monitoring platform.
        </p>

        <h2 id="acceptable-use">Acceptable use</h2>
        <p>You agree to use SourceRipple responsibly and within acceptable technical limits:</p>
        <ul>
          <li>
            <strong>Honor robots.txt:</strong> You may only configure watches on publicly accessible
            URLs where monitoring complies with the target website&apos;s policies and terms.
          </li>
          <li>
            <strong>No aggressive polling:</strong> The minimum check interval is 6 hours; watches
            must not be configured to overburden target hosts.
          </li>
          <li>
            <strong>No JavaScript execution:</strong> SourceRipple extracts plain content and does
            not execute untrusted JavaScript or bypass authentication walls.
          </li>
          <li>
            <strong>Security boundaries:</strong> You agree not to attempt to bypass safe fetching
            controls, access private network endpoints, or disrupt instance operations.
          </li>
        </ul>

        <h2 id="public-preview">Public preview &amp; SLA</h2>
        <p>
          SourceRipple is currently offered as an open-source public preview under the Apache-2.0
          license. The preview is provided as is without any express or implied warranty, uptime
          SLA, or service guarantee.
        </p>

        <h2 id="intellectual-property">Intellectual property</h2>
        <p>
          The SourceRipple software is open source under the Apache-2.0 license. Monitored pages and
          external content remain the property of their respective owners.
        </p>

        <h2 id="termination">Termination</h2>
        <p>
          You may stop using SourceRipple or request account deletion at any time. We reserve the
          right to suspend or remove accounts that violate acceptable use.
        </p>

        <h2 id="contact">Contact</h2>
        <p>
          For questions regarding these terms, open an issue on GitHub or use the security contact
          in SECURITY.md for anything sensitive.
        </p>
      </article>
    </div>
  );
}
