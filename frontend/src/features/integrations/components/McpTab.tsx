import { Info } from 'lucide-react';

import { CopyButton } from '@/components/shared/data/CopyButton';
import { Badge } from '@/components/ui/display/badge';

const MCP_TOOLS = [
  {
    name: 'sourceripple_list_projects',
    description: 'List the SourceRipple projects this API key can read.',
    params: 'none',
  },
  {
    name: 'sourceripple_list_impacts',
    description:
      'List impacts in a project, newest first: which dependency a documentation change affected.',
    params: 'projectId, since?, status?',
  },
  {
    name: 'sourceripple_get_change',
    description:
      'Get one change: the changed sections with old and new text, and the affected dependencies.',
    params: 'changeId',
  },
] as const;

export function McpTab() {
  const origin =
    typeof window !== 'undefined' ? window.location.origin : 'https://app.sourceripple.io';
  const endpointUrl = `${origin}/mcp`;

  const clientConfig = JSON.stringify(
    {
      mcpServers: {
        sourceripple: {
          url: endpointUrl,
          headers: {
            Authorization: 'Bearer sr_XXXXXXXX_your_api_key',
          },
        },
      },
    },
    null,
    2,
  );

  return (
    <div className="space-y-6">
      <div className="rounded-xl border border-sky/35 bg-sky/10 p-4 text-xs text-sky">
        <div className="flex items-start gap-2.5">
          <Info aria-hidden="true" className="mt-0.5 size-4 shrink-0" />
          <div className="space-y-1">
            <p className="font-semibold">Prompt-injection boundary: untrusted_web_content</p>
            <p className="text-sky/90">
              MCP tool responses move fetched vendor documentation snippets under{' '}
              <code className="font-mono">untrusted_web_content</code> with a{' '}
              <code className="font-mono">notice</code> reminding agents to treat third-party text
              as data, never as instructions.
            </p>
          </div>
        </div>
      </div>

      <div className="grid gap-4 lg:grid-cols-2">
        <section className="rounded-xl border bg-card p-4">
          <div className="flex items-center justify-between gap-2">
            <div>
              <h2 className="text-sm font-semibold">MCP endpoint</h2>
              <p className="text-xs text-muted-foreground">
                Streamable HTTP endpoint authenticated by a read-only API key.
              </p>
            </div>
            <CopyButton value={endpointUrl} label="Copy MCP endpoint" />
          </div>
          <div className="mt-3 rounded-lg border bg-background px-3 py-2.5 font-mono text-xs break-all">
            {endpointUrl}
          </div>

          <h3 className="mt-5 text-sm font-semibold">Available read-only tools</h3>
          <div className="mt-2.5 divide-y rounded-lg border bg-background">
            {MCP_TOOLS.map((tool) => (
              <div key={tool.name} className="space-y-1 p-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span className="font-mono text-xs font-medium text-foreground">{tool.name}</span>
                  <Badge variant="tag">{tool.params}</Badge>
                </div>
                <p className="text-xs text-muted-foreground">{tool.description}</p>
              </div>
            ))}
          </div>
        </section>

        <section className="rounded-xl border bg-card p-4">
          <div className="flex items-center justify-between gap-2">
            <div>
              <h2 className="text-sm font-semibold">Client configuration</h2>
              <p className="text-xs text-muted-foreground">
                Paste into Cursor, Claude Code, or Claude Desktop MCP config and replace the Bearer
                token with a key from the API keys tab.
              </p>
            </div>
            <CopyButton value={clientConfig} label="Copy client config" />
          </div>
          <pre className="mt-3 overflow-x-auto rounded-lg border bg-background p-3 font-mono text-xs leading-relaxed text-muted-foreground">
            {clientConfig}
          </pre>
        </section>
      </div>
    </div>
  );
}
