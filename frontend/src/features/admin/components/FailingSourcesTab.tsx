import type { ColumnDef } from '@tanstack/react-table';
import { useState } from 'react';

import { DataState } from '@/components/shared/data/DataState';
import { DataTable } from '@/components/shared/data/DataTable';
import { RelativeTime } from '@/components/shared/data/RelativeTime';
import { StatusBadge } from '@/components/shared/data/StatusBadge';
import { Button } from '@/components/ui/form/button';

import { type AdminSourceRow, useAdminSources } from '../api';

interface FailingSourcesTabProps {
  onInspectSourceRuns: (sourceId: string) => void;
}

export function FailingSourcesTab({ onInspectSourceRuns }: FailingSourcesTabProps) {
  const [page, setPage] = useState(0);
  const sources = useAdminSources('FAILING', page, 20);

  const columns: ColumnDef<AdminSourceRow>[] = [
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
      id: 'status',
      header: 'Status',
      cell: ({ row }) => (
        <StatusBadge status={row.original.status === 'ACTIVE' ? 'ACTIVE' : 'INACTIVE'} />
      ),
    },
    {
      id: 'failures',
      header: 'Failures',
      cell: ({ row }) => (
        <span className="font-mono text-xs text-rose">{row.original.consecutiveFailures}</span>
      ),
    },
    {
      id: 'error',
      header: 'Last error',
      cell: ({ row }) => (
        <span className="font-mono text-xs text-muted-foreground">
          {row.original.lastErrorCode ?? '—'}
        </span>
      ),
    },
    {
      id: 'watches',
      header: 'Watches',
      cell: ({ row }) => <span className="font-mono text-xs">{row.original.watchCount}</span>,
    },
    {
      id: 'lastChecked',
      header: 'Last checked',
      cell: ({ row }) => (
        <span className="text-xs">
          <RelativeTime at={row.original.lastCheckedAt} />
        </span>
      ),
    },
    {
      id: 'actions',
      header: '',
      cell: ({ row }) => (
        <div className="text-right">
          <Button
            type="button"
            variant="ghost"
            size="sm"
            onClick={() => onInspectSourceRuns(row.original.id)}
          >
            View runs
          </Button>
        </div>
      ),
    },
  ];

  if (sources.isLoading) {
    return <DataState kind="loading" />;
  }

  if (sources.isError) {
    return (
      <DataState
        kind="error"
        title="Failing sources unavailable"
        detail={sources.error instanceof Error ? sources.error.message : 'Please try again.'}
        onRetry={() => void sources.refetch()}
      />
    );
  }

  return (
    <DataTable
      rows={sources.data?.items ?? []}
      columns={columns}
      rowId={(row) => row.id}
      page={page}
      size={20}
      totalItems={sources.data?.totalItems ?? 0}
      onPageChange={setPage}
      label="Failing sources"
      empty={
        <DataState
          kind="empty"
          title="No failing sources"
          detail="Every monitored documentation source is currently healthy."
        />
      }
    />
  );
}
