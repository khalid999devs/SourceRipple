import { ArrowRight, Plug, Search, Webhook } from 'lucide-react';

import { REPO_URL } from '@/marketing/hooks/useGitHubRepo';

export function DevelopersSection() {
  return (
    <section className="split" id="developers">
      <div className="m-wrap">
        <div className="split-head">
          <h2 className="m-h2">
            Webhooks for your systems.
            <br />
            MCP for your agents.
          </h2>
          <div>
            <p className="m-lead">
              Every event is HMAC-signed and retried with backoff. Every impact is one tool call
              away from the agent that writes your code.
            </p>
            <a href={`${REPO_URL}#readme`} target="_blank" rel="noreferrer" className="more">
              Read the API docs
              <ArrowRight className="lucide" aria-hidden="true" />
            </a>
          </div>
        </div>

        <div className="cards">
          <article className="card">
            <header>
              <Webhook className="lucide" aria-hidden="true" />
              <b>impact.detected</b>
              <span className="muted">POST hooks.northwind.dev</span>
              <span className="chip">
                <i className="ok" />
                200 · 1 attempt
              </span>
            </header>
            <pre className="mono">
              <span className="subtle">X-SR-Signature: v1=8f41…c2a9</span>
              {'\n{\n'}
              <Field k="type" v="impact.detected" />
              <Field k="project" v="E-commerce" />
              <Field k="dependency" v="payment-service" />
              <Field k="section" v="payments/parameters" />
              <Field k="source" v="https://pay.vendor.dev/docs/payments" />
              {'  '}
              <span className="k">&quot;versions&quot;</span>
              {': { '}
              <span className="k">&quot;from&quot;</span>
              {': 11, '}
              <span className="k">&quot;to&quot;</span>
              {': 12 }\n}'}
            </pre>
          </article>

          <article className="card">
            <header>
              <Plug className="lucide" aria-hidden="true" />
              <b>MCP</b>
              <span className="muted">E-commerce key · read only</span>
            </header>
            <div className="chat">
              <p className="ask">Did any vendor change affect us today?</p>
              <div className="tool">
                <Search className="lucide" aria-hidden="true" />
                <span className="mono">sourceripple_list_impacts</span>
                <span className="subtle">1 result</span>
              </div>
              <p className="answer">
                Yes. pay.vendor.dev renamed <code>customer_id</code> to{' '}
                <code>customer_reference</code> in payments/parameters. payment-service and
                checkout-module both send it.
              </p>
            </div>
          </article>
        </div>
      </div>
    </section>
  );
}

function Field({ k, v }: { k: string; v: string }) {
  return (
    <>
      {'  '}
      <span className="k">&quot;{k}&quot;</span>
      {': '}
      <span className="s">&quot;{v}&quot;</span>
      {',\n'}
    </>
  );
}
