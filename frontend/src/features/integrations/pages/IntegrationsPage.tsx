import { useQueries } from '@tanstack/react-query';
import { useSearchParams } from 'react-router';

import { features } from '@/app/features';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/display/tabs';
import { useMe } from '@/features/auth/api';
import { useProjectScope } from '@/features/projects/useProjectScope';

import { projectApiKeysQuery, projectWebhooksQuery } from '../api';
import { ApiKeysTab } from '../components/ApiKeysTab';
import { McpTab } from '../components/McpTab';
import { WebhooksTab } from '../components/WebhooksTab';

const VALID_TABS = new Set(features.apiKeysAndMcp ? ['webhooks', 'keys', 'mcp'] : ['webhooks']);

const tabClass =
  'rounded-none border-b-2 border-transparent px-0 data-[state=active]:border-primary data-[state=active]:bg-transparent';

export function IntegrationsPage() {
  const { data: me } = useMe();
  const { projects, activeProjects, projectId } = useProjectScope();
  const [params, setParams] = useSearchParams();

  const rawTab = params.get('tab') ?? 'webhooks';
  const activeTab = VALID_TABS.has(rawTab) ? rawTab : 'webhooks';
  const selectedDeliveryId = params.get('selected');

  const scopedProjects = projectId
    ? activeProjects.filter((item) => item.id === projectId)
    : activeProjects;

  const projectOptions = activeProjects.flatMap((item) =>
    item.id ? [{ id: item.id, name: item.name ?? item.id }] : [],
  );

  const webhookQueries = useQueries({
    queries: scopedProjects.map((item) => projectWebhooksQuery(item.id ?? '')),
  });
  const apiKeyQueries = useQueries({
    queries: features.apiKeysAndMcp
      ? scopedProjects.map((item) => projectApiKeysQuery(item.id ?? ''))
      : [],
  });

  const webhooks = webhookQueries
    .flatMap((result) => result.data ?? [])
    .sort((a, b) => (Date.parse(b.createdAt) || 0) - (Date.parse(a.createdAt) || 0));

  const apiKeys = apiKeyQueries
    .flatMap((result) => result.data ?? [])
    .sort((a, b) => (Date.parse(b.createdAt) || 0) - (Date.parse(a.createdAt) || 0));

  const webhooksError = webhookQueries.find((query) => query.isError);
  const apiKeysError = apiKeyQueries.find((query) => query.isError);

  function setTab(nextTab: string) {
    setParams(
      (current) => {
        const next = new URLSearchParams(current);
        next.set('tab', nextTab);
        if (nextTab !== 'webhooks') {
          next.delete('selected');
        }
        return next;
      },
      { replace: true },
    );
  }

  function setSelectedDelivery(deliveryId?: string) {
    setParams(
      (current) => {
        const next = new URLSearchParams(current);
        if (deliveryId) {
          next.set('selected', deliveryId);
        } else {
          next.delete('selected');
        }
        return next;
      },
      { replace: true },
    );
  }

  return (
    <div className="mx-auto w-full max-w-[1440px] px-4 py-5 lg:px-8 lg:py-6">
      <h1 className="text-[22px] font-semibold">Integrations</h1>
      <p className="mt-1 text-sm text-muted-foreground">
        {features.apiKeysAndMcp
          ? 'Send signed webhook events to external tools, manage read-only API keys, and connect MCP clients.'
          : 'Send signed webhook events to external tools.'}
      </p>

      <Tabs value={activeTab} onValueChange={setTab} className="mt-8 gap-6">
        <TabsList
          aria-label="Integrations"
          className="h-9 w-full justify-start gap-5 rounded-none border-0 border-b bg-transparent p-0"
        >
          <TabsTrigger value="webhooks" className={tabClass}>
            Webhooks
          </TabsTrigger>
          {features.apiKeysAndMcp && (
            <>
              <TabsTrigger value="keys" className={tabClass}>
                API keys
              </TabsTrigger>
              <TabsTrigger value="mcp" className={tabClass}>
                MCP
              </TabsTrigger>
            </>
          )}
        </TabsList>

        <TabsContent value="webhooks">
          <WebhooksTab
            projects={projectOptions}
            selectedProjectId={projectId}
            webhooks={webhooks}
            isLoading={projects.isLoading || webhookQueries.some((query) => query.isLoading)}
            isError={Boolean(webhooksError)}
            errorMessage={
              webhooksError?.error instanceof Error ? webhooksError.error.message : undefined
            }
            onRetry={() => webhookQueries.forEach((query) => void query.refetch())}
            roles={me?.roles}
            selectedDeliveryId={selectedDeliveryId}
            onSelectDelivery={setSelectedDelivery}
          />
        </TabsContent>

        {features.apiKeysAndMcp && (
          <>
            <TabsContent value="keys">
              <ApiKeysTab
                projects={projectOptions}
                selectedProjectId={projectId}
                apiKeys={apiKeys}
                isLoading={projects.isLoading || apiKeyQueries.some((query) => query.isLoading)}
                isError={Boolean(apiKeysError)}
                errorMessage={
                  apiKeysError?.error instanceof Error ? apiKeysError.error.message : undefined
                }
                onRetry={() => apiKeyQueries.forEach((query) => void query.refetch())}
                roles={me?.roles}
              />
            </TabsContent>

            <TabsContent value="mcp">
              <McpTab />
            </TabsContent>
          </>
        )}
      </Tabs>
    </div>
  );
}
