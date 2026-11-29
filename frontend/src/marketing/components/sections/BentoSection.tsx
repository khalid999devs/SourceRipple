import { Check, X } from 'lucide-react';

export function BentoSection() {
  return (
    <section className="m-section" id="product">
      <div className="m-wrap">
        <div className="m-head">
          <h2 className="m-h2">Built for the whole review loop</h2>
          <p className="m-text">
            From the first fetch to a resolved impact, every step keeps its evidence.
          </p>
        </div>
        <div className="bento">
          {/* Tile 1: Section-level diffs (is-wide) */}
          <article className="m-panel tile is-wide">
            <div className="tile-art">
              <div className="page-art">
                <div className="mini mini-sections">
                  <div className="is-ignored">
                    <span>navigation</span>
                    <span>ignored</span>
                  </div>
                  <div>
                    <span>overview</span>
                    <span>same</span>
                  </div>
                  <div className="is-changed">
                    <span>parameters</span>
                    <span>changed</span>
                  </div>
                  <div>
                    <span>errors</span>
                    <span>same</span>
                  </div>
                  <div className="is-ignored">
                    <span>footer</span>
                    <span>ignored</span>
                  </div>
                </div>
                <div className="mini">
                  <div className="mini-head">
                    <span>payments/parameters</span>
                    <span>v11 → v12</span>
                  </div>
                  <div className="diff">
                    <div className="diff-line">
                      <span className="ln">2</span>
                      <span>Send these fields in the JSON body of POST /v1/payments.</span>
                    </div>
                    <div className="diff-line del">
                      <span className="ln">3</span>
                      <span>
                        <del>customer_id</del> · string · required
                      </span>
                    </div>
                    <div className="diff-line add">
                      <span className="ln">3</span>
                      <span>
                        <ins>customer_reference</ins> · string · required
                      </span>
                    </div>
                    <div className="diff-line">
                      <span className="ln">4</span>
                      <span>amount · integer · required</span>
                    </div>
                  </div>
                </div>
              </div>
            </div>
            <div className="tile-copy">
              <h3 className="m-h3">Section-level diffs</h3>
              <p>
                Each section is hashed on its own, so you read the one line that
                changed instead of forty.
              </p>
            </div>
          </article>

          {/* Tile 2: Dependency mapping */}
          <article className="m-panel tile">
            <div className="tile-art is-tight">
              <div className="mini">
                <table className="matrix">
                  <thead>
                    <tr>
                      <th />
                      <th className="is-changed">parameters</th>
                      <th>errors</th>
                      <th>rate-limits</th>
                    </tr>
                  </thead>
                  <tbody>
                    <tr>
                      <td>payment-service</td>
                      <td className="col-changed">
                        <span className="dot is-hit" />
                      </td>
                      <td />
                      <td />
                    </tr>
                    <tr>
                      <td>checkout-module</td>
                      <td className="col-changed">
                        <span className="dot is-hit" />
                      </td>
                      <td />
                      <td />
                    </tr>
                    <tr>
                      <td>api-throttle</td>
                      <td className="col-changed" />
                      <td />
                      <td>
                        <span className="dot" />
                      </td>
                    </tr>
                  </tbody>
                </table>
              </div>
            </div>
            <div className="tile-copy">
              <h3 className="m-h3">Dependency mapping</h3>
              <p>Which service relies on which section, across every project.</p>
            </div>
          </article>

          {/* Tile 3: Impact triage */}
          <article className="m-panel tile">
            <div className="tile-art">
              <div className="mini rows">
                <div>
                  <span className="badge badge-amber">NEW</span>
                  payment-service
                  <span className="t">2h ago</span>
                </div>
                <div>
                  <span className="badge badge-amber">NEW</span>
                  checkout-module
                  <span className="t">2h ago</span>
                </div>
                <div>
                  <span className="badge badge-sky">INVESTIGATING</span>
                  api-throttle
                  <span className="t">4d ago</span>
                </div>
                <div>
                  <span className="badge badge-emerald">RESOLVED</span>
                  meal-sync
                  <span className="t">9d ago</span>
                </div>
              </div>
            </div>
            <div className="tile-copy">
              <h3 className="m-h3">Impact triage</h3>
              <p>Every impact gets a status, a note and a full history.</p>
            </div>
          </article>

          {/* Tile 4: Roles and teams */}
          <article className="m-panel tile">
            <div className="tile-art">
              <div className="mini rows">
                <div>
                  <span className="avatar">KH</span>
                  Khalid
                  <span className="tag">Owner</span>
                  <span className="role">MAINTAINER</span>
                </div>
                <div>
                  <span className="avatar">AJ</span>
                  Ajoy
                  <span className="role">MAINTAINER</span>
                </div>
                <div>
                  <span className="avatar">IM</span>
                  Imrul
                  <span className="role">REVIEWER</span>
                </div>
              </div>
            </div>
            <div className="tile-copy">
              <h3 className="m-h3">Roles and teams</h3>
              <p>
                Maintainers configure, reviewers triage, admins run the instance.
              </p>
            </div>
          </article>

          {/* Tile 5: Safe by design */}
          <article className="m-panel tile">
            <div className="tile-art">
              <div className="mini guard">
                <div>
                  <Check className="lucide ok" aria-hidden="true" />
                  robots.txt
                  <b>allowed</b>
                </div>
                <div>
                  <X className="lucide no" aria-hidden="true" />
                  169.254.169.254
                  <b>blocked</b>
                </div>
                <div>
                  <Check className="lucide ok" aria-hidden="true" />
                  redirects
                  <b>2 / 3</b>
                </div>
                <div>
                  <Check className="lucide ok" aria-hidden="true" />
                  response
                  <b>412 KB / 5 MB</b>
                </div>
              </div>
            </div>
            <div className="tile-copy">
              <h3 className="m-h3">Safe by design</h3>
              <p>
                Private addresses are blocked, robots.txt is honored and every
                response is capped.
              </p>
            </div>
          </article>
        </div>
      </div>
    </section>
  );
}
