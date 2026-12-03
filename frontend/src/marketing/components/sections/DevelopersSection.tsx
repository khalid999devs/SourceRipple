import { Bot, Check, Copy, Wrench } from 'lucide-react';
import { useEffect, useRef, useState } from 'react';
import { toast } from 'sonner';

import { CodeTabs } from '@/marketing/components/CodeTabs';

const MCP_URL = 'https://app.sourceripple.dev/mcp';

export function DevelopersSection() {
  const [copied, setCopied] = useState(false);
  const timer = useRef<number | undefined>(undefined);

  useEffect(() => () => window.clearTimeout(timer.current), []);

  async function handleCopy() {
    try {
      await navigator.clipboard.writeText(MCP_URL);
    } catch {
      toast.error("Couldn't copy");
      return;
    }
    toast.success('Copied');
    setCopied(true);
    window.clearTimeout(timer.current);
    timer.current = window.setTimeout(() => setCopied(false), 2000);
  }

  return (
    <section className="m-section" id="developers">
      <div className="m-wrap">
        <div className="m-head">
          <h2 className="m-h2">
            Webhooks for your systems.
            <br />
            MCP for your agents.
          </h2>
          <p className="m-text">Every event is HMAC-signed. Every impact is one tool call away.</p>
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
                  payment-service still sends <code>customer_id</code> to POST /v1/payments. The
                  vendor renamed it to <code>customer_reference</code> two hours ago.
                </p>
              </div>
            </div>
            <div className="panel-foot">
              <span className="mono">&quot;url&quot;: &quot;{MCP_URL}&quot;</span>
              <button
                type="button"
                aria-label="Copy MCP server URL"
                onClick={() => void handleCopy()}
                className="-mr-[14px] ml-auto inline-flex size-[44px] cursor-pointer items-center justify-center text-muted-foreground hover:text-foreground"
              >
                {copied ? (
                  <Check className="lucide text-emerald" aria-hidden="true" />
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
