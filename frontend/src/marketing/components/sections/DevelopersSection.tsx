import { useState } from 'react';
import { Bot, Check, Copy, Wrench } from 'lucide-react';
import { CodeTabs } from '../CodeTabs';

export function DevelopersSection() {
  const [copied, setCopied] = useState(false);

  function handleCopy() {
    void navigator.clipboard.writeText('https://app.sourceripple.dev/mcp');
    setCopied(true);
    setTimeout(() => setCopied(false), 2000);
  }

  return (
    <section className="m-section" id="developers">
      <div className="m-wrap">
        <div className="m-head">
          <h2 className="m-h2">Webhooks for your systems. MCP for your agents.</h2>
          <p className="m-text">
            Every event is HMAC-signed. Every impact is one tool call away.
          </p>
        </div>
        <div className="dev">
          <CodeTabs />

          <article className="m-panel window">
            <div className="panel-head">
              <span className="who">
                <Bot className="lucide" aria-hidden="true" />
                Agent
              </span>
              <span className="t">MCP · E-commerce key</span>
            </div>
            <div className="agent">
              <div className="say is-user">
                <span className="who">YOU</span>
                <p>Did any vendor change affect us today?</p>
              </div>

              <div className="call">
                <div className="call-head">
                  <Wrench className="lucide" aria-hidden="true" />
                  sourceripple_list_impacts
                  <span className="t">{'{ "status": "NEW" }'}</span>
                </div>
                <div className="call-body">
                  <div>1 impact · payment-service · payments/parameters</div>
                </div>
              </div>

              <div className="call">
                <div className="call-head">
                  <Wrench className="lucide" aria-hidden="true" />
                  sourceripple_get_change
                  <span className="t">chg_7Hk2pQ</span>
                </div>
                <div className="call-body diff">
                  <div className="row">
                    <span className="subtle">3</span>
                    <span>
                      <del>customer_id</del> · string · required
                    </span>
                  </div>
                  <div className="row">
                    <span className="subtle">3</span>
                    <span>
                      <ins>customer_reference</ins> · string · required
                    </span>
                  </div>
                </div>
              </div>

              <div className="say">
                <span className="who">AGENT</span>
                <p>
                  payment-service still sends <code>customer_id</code> to POST
                  /v1/payments. The vendor renamed it to{' '}
                  <code>customer_reference</code> two hours ago.
                </p>
              </div>
            </div>
            <div className="panel-foot">
              <span className="mono">&quot;url&quot;: &quot;https://app.sourceripple.dev/mcp&quot;</span>
              <span className="spacer" />
              <button
                type="button"
                aria-label="Copy MCP server URL"
                onClick={handleCopy}
                className="cursor-pointer text-[#8a92a4] hover:text-[#e8ebf1]"
              >
                {copied ? (
                  <Check className="lucide text-[#3ccf8e]" aria-hidden="true" />
                ) : (
                  <Copy className="lucide" aria-hidden="true" />
                )}
              </button>
            </div>
          </article>
        </div>
      </div>
    </section>
  );
}
