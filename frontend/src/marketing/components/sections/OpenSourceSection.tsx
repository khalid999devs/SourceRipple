import { ArrowRight, GitFork, Scale, Star, Users } from 'lucide-react';
import { ActivityGrid } from '../ActivityGrid';
import { GitHubIcon } from '../GitHubStars';
import { useGitHubStars } from '../../hooks/useGitHubStars';

export function OpenSourceSection() {
  const stars = useGitHubStars() ?? 54;

  return (
    <section className="m-section">
      <div className="m-wrap oss">
        <div>
          <h2 className="m-h2">Open source, Apache-2.0</h2>
          <p className="m-text">
            Read the code, open an issue or send a pull request. The roadmap
            lives in the open.
          </p>
          <div className="m-ctas">
            <a
              href="https://github.com/khalid999devs/SourceRipple"
              target="_blank"
              rel="noreferrer"
              className="btn btn-secondary btn-lg btn-pill"
            >
              <Star className="lucide fill-current" aria-hidden="true" />
              Star on GitHub
            </a>
            <a
              href="https://github.com/khalid999devs/SourceRipple/blob/develop/CONTRIBUTING.md"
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
              <GitHubIcon className="lucide" />
              khalid999devs / SourceRipple
            </span>
            <span className="tag">Public</span>
          </div>

          <div className="repo-body">
            <p className="repo-desc">
              Change intelligence for the web dependencies of software teams.
            </p>

            <div>
              <div className="langs">
                <span style={{ width: '58%', background: 'var(--violet)' }} />
                <span style={{ width: '38%', background: 'var(--primary)' }} />
                <span style={{ flex: 1, background: 'var(--surface-3)' }} />
              </div>
              <div className="langs-key">
                <span>
                  <i style={{ background: 'var(--violet)' }} />
                  Java 58%
                </span>
                <span>
                  <i style={{ background: 'var(--primary)' }} />
                  TypeScript 38%
                </span>
                <span>
                  <i style={{ background: 'var(--surface-3)' }} />
                  Other 4%
                </span>
              </div>
            </div>

            <ActivityGrid />

            <div className="repo-stats">
              <span>
                <Star className="lucide" aria-hidden="true" />
                {stars}
              </span>
              <span>
                <GitFork className="lucide" aria-hidden="true" />
                6
              </span>
              <span>
                <Users className="lucide" aria-hidden="true" />
                3 contributors
              </span>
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
