import { Mail } from 'lucide-react';

import { CopyButton } from '@/components/shared/data/CopyButton';
import { LegalToc } from '@/marketing/components/legal/LegalToc';
import { PageMeta } from '@/marketing/components/PageMeta';

const CONTACT_EMAIL = 'khalidahammeduzzal@gmail.com';

const SECTIONS = [{ id: 'email', label: 'Email' }];

export function ContactPage() {
  return (
    <div className="m-wrap legal">
      <PageMeta
        title="Contact · SourceRipple"
        description="How to reach the people who build SourceRipple."
        path="/contact"
      />
      <LegalToc path="/contact" sections={SECTIONS} />

      <article className="doc">
        <h1>Contact</h1>
        <div className="draft">Built for the CSE 3220 Software Engineering Lab</div>

        <h2 id="email">Email</h2>
        <p>
          Questions about the project, a request to delete your account, or anything else: email the
          team and we will get back to you.
        </p>
        <div className="contact-mail">
          <Mail aria-hidden="true" />
          <a href={`mailto:${CONTACT_EMAIL}`} className="mono">
            {CONTACT_EMAIL}
          </a>
          <CopyButton value={CONTACT_EMAIL} />
        </div>
      </article>
    </div>
  );
}
