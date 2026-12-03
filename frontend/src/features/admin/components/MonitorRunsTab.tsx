import type { ColumnDef } from '@tanstack/react-table';
import { useState } from 'react';

import { DataState } from '@/components/shared/data/DataState';
import { DataTable } from '@/components/shared/data/DataTable';
import { RelativeTime } from '@/components/shared/data/RelativeTime';
import { StatusBadge } from '@/components/shared/data/StatusBadge';
import { Badge } from '@/components/ui/display/badge';
import { Button } from '@/components/ui/form/button';

import { type AdminMonitorRun, useAdminMonitorRuns } from '../api';

const OUTCOMES = [
  'BASELINE',
  'UNCHANGED',
  'NOT_MODIFIED',
  'CHANGED',
  'FAILED_RETRYABLE',
  'FAILED_PERMANENT',
  'BLOCKED',
] as const;

const TRIGGERS = ['BASELINE', 'SCHEDULED', 'MANUAL', 'TICK'] as const;

interface MonitorRunsTabProps {
  sourceFilter: string;
  onClearSourceFilter: () => void;
}

export function MonitorRunsTab({ sourceFilter, onClearSourceFilter }: MonitorRunsTabProps) {
  const [outcome, setOutcome] = useState('');
  const [trigger, setTrigger] = useState('');
  const [page, setPage] = useState(0);

  const runs = useAdminMonitorRuns(outcome, trigger, sourceFilter, page, 20);

  const columns: ColumnDef<AdminMonitorRun>[] = [
    {
      id: 'outcome',
      header: 'Outcome',
      cell: ({ row }) => (
        <StatusBadge status={row.original.outcome as Parameters<typeof StatusBadge>[0]['status']} />
      ),
    },
    {
      id: 'source',
      header: 'Source',
      cell: ({ row }) => (
        <div className="max-w-md min-w-0 py-1">
          <p className="truncate font-mono text-xs">{row.original.url}</p>
          <p className="text-[11px] text-muted-foreground">{row.original.organization}</p>
        </div>
      ),
    },
    {
      id: 'trigger',
      header: 'Trigger',
      cell: ({ row }) => <Badge variant="tag">{row.original.trigger}</Badge>,
    },
    {
      id: 'http',
      header: 'HTTP / Error',
      cell: ({ row }) => (
        <span className="font-mono text-xs text-muted-foreground">
          {row.original.httpStatus ?? row.original.errorCode ?? '—'}
        </span>
      ),
    },
    {
      id: 'duration',
      header: 'Duration',
      cell: ({ row }) => (
        <span className="font-mono text-xs text-muted-foreground">
          {row.original.durationMs !== null ? `${row.original.durationMs} ms` : '—'}
        </span>
      ),
    },
    {
      id: 'startedAt',
      header: 'Started',
      cell: ({ row }) => (
        <span className="text-xs">
          <RelativeTime at={row.original.startedAt} />
        </span>
      ),
    },
  ];

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex flex-wrap items-center gap-2">
          <select
            aria-label="Filter by outcome"
            value={outcome}
            onChange={(event) => {
              setOutcome(event.target.value);
              setPage(0);
            }}
            className="h-9 rounded-md border bg-card px-2.5 text-xs outline-none focus-visible:border-primary"
          >
            <option value="">All outcomes</option>
            {OUTCOMES.map((item) => (
              <option key={item} value={item}>
                {item}
              </option>
            ))}
          </select>

          <select
            aria-label="Filter by trigger"
            value={trigger}
            onChange={(event) => {
              setTrigger(event.target.value);
              setPage(0);
            }}
            className="h-9 rounded-md border bg-card px-2.5 text-xs outline-none focus-visible:border-primary"
          >
            <option value="">All triggers</option>
            {TRIGGERS.map((item) => (
              <option key={item} value={item}>
                {item}
              </option>
            ))}
          </select>

          {sourceFilter && (
            <Button type="button" variant="outline" size="sm" onClick={onClearSourceFilter}>
              Clear source filter
            </Button>
          )}
        </div>

        <span className="font-mono text-xs text-muted-foreground">
          {runs.data?.totalItems ?? 0} runs
        </span>
      </div>

      {runs.isLoading ? (
        <DataState kind="loading" />
      ) : runs.isError ? (
        <DataState
          kind="error"
          title="Monitor runs unavailable"
          detail={runs.error instanceof Error ? runs.error.message : 'Please try again.'}
          onRetry={() => void runs.refetch()}
        />
      ) : (
        <DataTable
          rows={runs.data?.items ?? []}
          columns={columns}
          rowId={(row) => row.id}
          page={page}
          size={20}
          totalItems={runs.data?.totalItems ?? 0}
          onPageChange={setPage}
          label="Monitor runs"
          empty={
            <DataState
              kind="empty"
              title="No monitor runs match these filters"
              detail="Scheduled and manual fetches appear here once watches run."
            />
          }
        />
      )}
    </div>
  );
}
