import { Skeleton } from '@/components/ui/display/skeleton';

import type { AdminStats } from '../api';

interface AdminStatsStripProps {
  stats?: AdminStats;
  isLoading: boolean;
}

export function AdminStatsStrip({ stats, isLoading }: AdminStatsStripProps) {
  if (isLoading) {
    return (
      <div className="grid grid-cols-2 overflow-hidden rounded-xl border bg-card sm:grid-cols-3 lg:grid-cols-6">
        {[0, 1, 2, 3, 4, 5].map((item) => (
          <div
            key={item}
            className="space-y-2 border-b p-4 last:border-r-0 sm:border-r lg:border-b-0"
          >
            <Skeleton className="h-3 w-20" />
            <Skeleton className="h-6 w-12" />
          </div>
        ))}
      </div>
    );
  }

  if (!stats) {
    return null;
  }

  const cells = [
    { label: 'Users', value: String(stats.users) },
    { label: 'Organizations', value: String(stats.organizations) },
    { label: 'Active watches', value: String(stats.activeWatches) },
    { label: 'Checks · 24h', value: String(stats.checksLast24h) },
    { label: 'Changes / Impacts', value: `${stats.changes} / ${stats.impacts}` },
    {
      label: 'Webhook success',
      value: stats.webhookSuccessRate === null ? '—' : `${stats.webhookSuccessRate}%`,
    },
  ];

  return (
    <div className="grid grid-cols-2 divide-x divide-y overflow-hidden rounded-xl border bg-card sm:grid-cols-3 lg:grid-cols-6 lg:divide-y-0">
      {cells.map((cell) => (
        <div key={cell.label} className="p-4">
          <p className="text-xs text-muted-foreground">{cell.label}</p>
          <p className="mt-1.5 font-mono text-2xl font-semibold tracking-tight">{cell.value}</p>
        </div>
      ))}
    </div>
  );
}
