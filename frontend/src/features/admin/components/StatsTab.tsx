import { Pause, Play } from 'lucide-react';
import { useState, type FormEvent } from 'react';

import { DataState } from '@/components/shared/data/DataState';
import { Button } from '@/components/ui/form/button';
import { Input } from '@/components/ui/form/input';
import { Label } from '@/components/ui/form/label';

import { type AdminStats, useAdminWatchPause } from '../api';

interface StatsTabProps {
  stats?: AdminStats;
  isLoading: boolean;
  isError: boolean;
  errorMessage?: string;
  onRetry: () => void;
}

export function StatsTab({ stats, isLoading, isError, errorMessage, onRetry }: StatsTabProps) {
  const [watchId, setWatchId] = useState('');
  const watchPause = useAdminWatchPause();

  function submitPause(pause: boolean, event?: FormEvent) {
    event?.preventDefault();
    const id = watchId.trim();
    if (!id) return;
    watchPause.mutate({ watchId: id, pause });
  }

  if (isLoading) {
    return <DataState kind="loading" />;
  }

  if (isError || !stats) {
    return (
      <DataState
        kind="error"
        title="System statistics unavailable"
        detail={errorMessage ?? 'Please try again.'}
        onRetry={onRetry}
      />
    );
  }

  const metrics = [
    { label: 'Total accounts', value: stats.users, note: 'Registered users across all roles' },
    { label: 'Organizations', value: stats.organizations, note: 'Active workspaces on this node' },
    { label: 'Active watches', value: stats.activeWatches, note: 'Currently scheduled endpoints' },
    { label: 'Checks (last 24h)', value: stats.checksLast24h, note: 'Completed monitor runs' },
    { label: 'Detected changes', value: stats.changes, note: 'Recorded source diff revisions' },
    { label: 'Impacts recorded', value: stats.impacts, note: 'Dependency impacts triaged or open' },
    {
      label: 'Webhook delivery rate',
      value: stats.webhookSuccessRate === null ? '—' : `${stats.webhookSuccessRate}%`,
      note: 'Delivered out of finished outbox rows',
    },
  ];

  return (
    <div className="space-y-6">
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        {metrics.map((metric) => (
          <div key={metric.label} className="rounded-xl border bg-card p-4">
            <p className="text-xs text-muted-foreground">{metric.label}</p>
            <p className="mt-2 font-mono text-2xl font-semibold tracking-tight">{metric.value}</p>
            <p className="mt-1 text-[11px] text-muted-foreground">{metric.note}</p>
          </div>
        ))}
      </div>

      <section className="max-w-xl rounded-xl border bg-card p-4">
        <h2 className="text-sm font-semibold">Watch moderation</h2>
        <p className="mt-1 text-xs text-muted-foreground">
          Pause or resume any watch across organizations if a third-party host is rate-limiting or
          misbehaving.
        </p>
        <form
          onSubmit={(event) => submitPause(true, event)}
          className="mt-4 flex flex-wrap items-end gap-2"
        >
          <div className="min-w-60 flex-1 space-y-1.5">
            <Label htmlFor="admin-watch-id">Watch ID (UUID)</Label>
            <Input
              id="admin-watch-id"
              value={watchId}
              onChange={(event) => setWatchId(event.target.value)}
              placeholder="00000000-0000-0000-0000-000000000000"
              className="h-9 font-mono text-xs"
            />
          </div>
          <Button
            type="submit"
            variant="secondary"
            size="sm"
            disabled={!watchId.trim() || watchPause.isPending}
          >
            <Pause aria-hidden="true" />
            Pause watch
          </Button>
          <Button
            type="button"
            variant="outline"
            size="sm"
            disabled={!watchId.trim() || watchPause.isPending}
            onClick={() => submitPause(false)}
          >
            <Play aria-hidden="true" />
            Resume
          </Button>
        </form>
      </section>
    </div>
  );
}
