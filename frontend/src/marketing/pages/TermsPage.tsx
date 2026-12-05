import { Link } from 'react-router';

import { Badge } from '@/components/ui/display/badge';
import { LegalToc } from '@/marketing/components/legal/LegalToc';
import { PageMeta } from '@/marketing/components/PageMeta';

const SECTIONS = [
  { id: 'acceptance', label: 'Acceptance of terms' },
  { id: 'acceptable-use', label: 'Acceptable use' },
  { id: 'public-preview', label: 'Public preview & SLA' },
  { id: 'intellectual-property', label: 'Intellectual property' },
  { id: 'termination', label: 'Termination' },
  { id: 'contact', label: 'Contact' },
];

export function TermsPage() {
  return (
    <div className="m-wrap legal">
      <PageMeta
        title="Terms · SourceRipple"
        description="Acceptable use and public preview terms for SourceRipple."
        path="/terms"
      />
      <LegalToc path="/terms" sections={SECTIONS} />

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
          Questions about these terms? Reach us on the{' '}
          <Link to="/contact" className="link">
            contact page
          </Link>
          . Report security issues privately as described in SECURITY.md.
        </p>
      </article>
    </div>
  );
}
