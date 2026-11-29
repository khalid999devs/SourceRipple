import { Bot, Inbox, Webhook } from 'lucide-react';

export function HowItWorksSection() {
  return (
    <section className="m-section" id="how">
      <div className="m-wrap">
        <div className="m-head">
          <h2 className="m-h2">How it works</h2>
          <p className="m-text">
            Four steps from a vendor edit to the team that needs to know.
          </p>
        </div>
        <div className="m-panel steps">
          {/* Step 1 */}
          <div className="step-cell">
            <div className="step-art">
              <div className="mini mini-url">
                <span className="pulse" />
                vendor/payments
                <span className="t">200</span>
              </div>
              <span className="mini-caption">checked 2m ago · every 6 h</span>
            </div>
            <div className="step-copy">
              <span className="num">01</span>
              <h3 className="m-h3">Monitor</h3>
              <p>
                Add a URL. We fetch it safely, on your schedule, and keep every
                version.
              </p>
            </div>
          </div>

          {/* Step 2 */}
          <div className="step-cell">
            <div className="step-art">
              <div className="mini mini-sections">
                <div>
                  <span>overview</span>
                  <span>same</span>
                </div>
                <div>
                  <span>authentication</span>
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
              </div>
            </div>
            <div className="step-copy">
              <span className="num">02</span>
              <h3 className="m-h3">Compare</h3>
              <p>
                Pages are split into sections, so a footer edit never reads as an
                API change.
              </p>
            </div>
          </div>

          {/* Step 3 */}
          <div className="step-cell">
            <div className="step-art">
              <svg
                className="graph"
                viewBox="0 0 260 150"
                fill="none"
                aria-hidden="true"
              >
                <path
                  d="M88 75 C 114 75, 114 25, 140 25"
                  stroke="#2dcbe3"
                  strokeWidth="1.25"
                />
                <path d="M88 75 L 140 75" stroke="#2dcbe3" strokeWidth="1.25" />
                <rect
                  x="0.5"
                  y="62.5"
                  width="87"
                  height="25"
                  rx="6"
                  fill="#141821"
                  stroke="#f2b54a"
                  strokeOpacity="0.6"
                />
                <text x="12" y="79" fill="#e8ebf1">
                  parameters
                </text>
                <rect
                  x="140.5"
                  y="12.5"
                  width="119"
                  height="25"
                  rx="6"
                  fill="#141821"
                  stroke="#2dcbe3"
                  strokeOpacity="0.5"
                />
                <text x="152" y="29" fill="#e8ebf1">
                  payment-service
                </text>
                <rect
                  x="140.5"
                  y="62.5"
                  width="119"
                  height="25"
                  rx="6"
                  fill="#141821"
                  stroke="#2dcbe3"
                  strokeOpacity="0.5"
                />
                <text x="152" y="79" fill="#e8ebf1">
                  checkout-module
                </text>
                <rect
                  x="140.5"
                  y="112.5"
                  width="119"
                  height="25"
                  rx="6"
                  fill="#0e1117"
                  stroke="#2b3242"
                />
                <text x="152" y="129" fill="#78819a">
                  api-throttle
                </text>
              </svg>
            </div>
            <div className="step-copy">
              <span className="num">03</span>
              <h3 className="m-h3">Map</h3>
              <p>Say once which services depend on which sections of a page.</p>
            </div>
          </div>

          {/* Step 4 */}
          <div className="step-cell">
            <div className="step-art">
              <div className="mini mini-out">
                <div>
                  <Inbox className="lucide" aria-hidden="true" />
                  Impact Inbox
                  <span className="t">2 new</span>
                </div>
                <div>
                  <Webhook className="lucide" aria-hidden="true" />
                  Webhook
                  <span className="t">200 · 142 ms</span>
                </div>
                <div>
                  <Bot className="lucide" aria-hidden="true" />
                  MCP
                  <span className="t">3 tools</span>
                </div>
              </div>
            </div>
            <div className="step-copy">
              <span className="num">04</span>
              <h3 className="m-h3">Deliver</h3>
              <p>
                Impacts reach your inbox, your webhooks and your agents.
              </p>
            </div>
          </div>
        </div>
      </div>
    </section>
  );
}
