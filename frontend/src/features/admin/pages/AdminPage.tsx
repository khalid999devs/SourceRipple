import { useState } from 'react';
import { useSearchParams } from 'react-router';

import { features } from '@/app/features';
import { Badge } from '@/components/ui/display/badge';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/display/tabs';

import { useAdminSources, useAdminStats } from '../api';
import { AdminStatsStrip } from '../components/AdminStatsStrip';
import { DemoTab } from '../components/DemoTab';
import { FailingSourcesTab } from '../components/FailingSourcesTab';
import { MonitorRunsTab } from '../components/MonitorRunsTab';
import { StatsTab } from '../components/StatsTab';
import { UsersTab } from '../components/UsersTab';

const VALID_TABS = new Set(
  features.adminFailingSourcesAndStats
    ? ['users', 'runs', 'failing', 'stats', 'demo']
    : ['users', 'runs', 'demo'],
);

const tabClass =
  'rounded-none border-b-2 border-transparent px-0 data-[state=active]:border-primary data-[state=active]:bg-transparent';

export function AdminPage() {
  const [params, setParams] = useSearchParams();
  const [sourceFilter, setSourceFilter] = useState('');

  const rawTab = params.get('tab') ?? 'users';
  const activeTab = VALID_TABS.has(rawTab) ? rawTab : 'users';

  const stats = useAdminStats();
  const failingCount = useAdminSources('FAILING', 0, 1).data?.totalItems ?? 0;

  function setTab(nextTab: string) {
    setParams(
      (current) => {
        const next = new URLSearchParams(current);
        next.set('tab', nextTab);
        return next;
      },
      { replace: true },
    );
  }

  return (
    <div className="mx-auto w-full max-w-[1440px] px-4 py-5 lg:px-8 lg:py-7">
      <h1 className="text-[22px] font-semibold">Admin</h1>
      <p className="mt-1 text-sm text-muted-foreground">
        {features.adminFailingSourcesAndStats
          ? 'Manage accounts and roles, inspect monitor runs and failing sources, and control demo fixtures.'
          : 'Manage accounts and roles, inspect monitor runs, and control demo fixtures.'}
      </p>

      <Tabs value={activeTab} onValueChange={setTab} className="mt-8 gap-6">
        <TabsList
          aria-label="Admin sections"
          className="h-9 w-full justify-start gap-5 overflow-x-auto rounded-none border-0 border-b bg-transparent p-0"
        >
          <TabsTrigger value="users" className={tabClass}>
            Users
          </TabsTrigger>
          <TabsTrigger value="runs" className={tabClass}>
            Monitor runs
          </TabsTrigger>
          {features.adminFailingSourcesAndStats && (
            <>
              <TabsTrigger value="failing" className={tabClass}>
                <span>Failing sources</span>
                {failingCount > 0 && <Badge variant="rose">{failingCount}</Badge>}
              </TabsTrigger>
              <TabsTrigger value="stats" className={tabClass}>
                Stats
              </TabsTrigger>
            </>
          )}
          <TabsTrigger value="demo" className={tabClass}>
            Demo
          </TabsTrigger>
        </TabsList>

        {(activeTab === 'users' || activeTab === 'runs' || activeTab === 'failing') && (
          <AdminStatsStrip stats={stats.data} isLoading={stats.isLoading} />
        )}

        <TabsContent value="users">
          <UsersTab />
        </TabsContent>

        <TabsContent value="runs">
          <MonitorRunsTab
            sourceFilter={sourceFilter}
            onClearSourceFilter={() => setSourceFilter('')}
          />
        </TabsContent>

        {features.adminFailingSourcesAndStats && (
          <>
            <TabsContent value="failing">
              <FailingSourcesTab
                onInspectSourceRuns={(sourceId) => {
                  setSourceFilter(sourceId);
                  setTab('runs');
                }}
              />
            </TabsContent>

            <TabsContent value="stats">
              <StatsTab
                stats={stats.data}
                isLoading={stats.isLoading}
                isError={stats.isError}
                errorMessage={stats.error instanceof Error ? stats.error.message : undefined}
                onRetry={() => void stats.refetch()}
              />
            </TabsContent>
          </>
        )}

        <TabsContent value="demo">
          <DemoTab />
        </TabsContent>
      </Tabs>
    </div>
  );
}
