import { ArrowRight, GitFork, Scale, Star, Users } from 'lucide-react';

import { Badge } from '@/components/ui/display/badge';
import { Button } from '@/components/ui/form/button';
import { ActivityGrid } from '@/marketing/components/ActivityGrid';
import { CTA_CLASS } from '@/marketing/components/cta';
import { GitHubIcon } from '@/marketing/components/GitHubStars';
import { REPO_URL, useGitHubRepo } from '@/marketing/hooks/useGitHubRepo';

const LANGUAGE_COLORS = ['var(--violet)', 'var(--primary)', 'var(--surface-3)'];

export function OpenSourceSection() {
  const repo = useGitHubRepo();

  return (
    <section className="m-section">
      <div className="m-wrap oss">
        <div>
          <h2 className="m-h2">Open source, Apache-2.0</h2>
          <p className="m-text">
            Read the code, open an issue or send a pull request. The roadmap lives in the open.
          </p>
          <div className="m-ctas">
            <Button asChild variant="secondary" size="xl" shape="pill" className={CTA_CLASS}>
              <a href={REPO_URL} target="_blank" rel="noreferrer">
                <GitHubIcon />
                Star on GitHub
              </a>
            </Button>
            <a
              href={`${REPO_URL}/blob/develop/CONTRIBUTING.md`}
              target="_blank"
              rel="noreferrer"
              className="link more"
            >
              Contributing guide
              <ArrowRight className="lucide" aria-hidden="true" />
            </a>
          </div>
        </div>

        <article className="m-panel">
          <div className="panel-head">
            <span className="who">
              <GitHubIcon />
              khalid999devs / SourceRipple
            </span>
            <Badge variant="tag">Public</Badge>
          </div>

          <div className="repo-body">
            <p className="repo-desc">
              Change intelligence for the web dependencies of software teams.
            </p>

            {repo?.languages && (
              <div>
                <div className="langs">
                  {repo.languages.map((language, index) => (
                    <span
                      key={language.name}
                      style={{ width: `${language.percent}%`, background: LANGUAGE_COLORS[index] }}
                    />
                  ))}
                </div>
                <div className="langs-key">
                  {repo.languages.map((language, index) => (
                    <span key={language.name}>
                      <i style={{ background: LANGUAGE_COLORS[index] }} />
                      {language.name} {language.percent}%
                    </span>
                  ))}
                </div>
              </div>
            )}

            {repo?.weeks && repo.weeks.length > 0 && <ActivityGrid weeks={repo.weeks} />}

            <div className="repo-stats">
              {repo?.stars != null && (
                <span>
                  <Star className="lucide" aria-hidden="true" />
                  {repo.stars}
                </span>
              )}
              {repo?.forks != null && (
                <span>
                  <GitFork className="lucide" aria-hidden="true" />
                  {repo.forks}
                </span>
              )}
              {repo?.contributors != null && (
                <span>
                  <Users className="lucide" aria-hidden="true" />
                  {repo.contributors} {repo.contributors === 1 ? 'contributor' : 'contributors'}
                </span>
              )}
              <span>
                <Scale className="lucide" aria-hidden="true" />
                Apache-2.0
              </span>
            </div>
          </div>
        </article>
      </div>
    </section>
  );
}
