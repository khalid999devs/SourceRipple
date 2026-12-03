import { Link } from 'react-router';

import { Button } from '@/components/ui/form/button';
import { CTA_CLASS } from '@/marketing/components/cta';
import { REPO_URL } from '@/marketing/hooks/useGitHubRepo';

export function CloserSection() {
  return (
    <section className="closer">
      <div className="m-wrap">
        <h2 className="m-h1">
          Start with one URL.
          <br />
          <span className="muted">Your first baseline takes under five minutes.</span>
        </h2>
        <div className="m-ctas">
          <Button asChild variant="inverse" size="xl" shape="pill" className={CTA_CLASS}>
            <Link to="/register">Get started</Link>
          </Button>
          <Button asChild variant="outline" size="xl" shape="pill" className={CTA_CLASS}>
            <a href={REPO_URL} target="_blank" rel="noreferrer">
              Star on GitHub
            </a>
          </Button>
        </div>
      </div>
    </section>
  );
}
