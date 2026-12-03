import { Link } from 'react-router';

import { Badge } from '@/components/ui/display/badge';
import type { components } from '@/lib/api/schema';

type Watch = components['schemas']['WatchResponse'];

export function SourceHealth({ watches }: { watches: Watch[] }) {
  const failing = watches.filter((watch) => watch.lastErrorCode);
  const paused = watches.filter((watch) => watch.status?.startsWith('PAUSED')).length;
  const active = watches.filter(
    (watch) => watch.status === 'ACTIVE' && !watch.lastErrorCode,
  ).length;
  const firstFailing = failing[0]?.canonicalUrl?.replace(/^https?:\/\//, '');

  const rows = [
    { label: 'Active', count: active, variant: 'emerald' as const },
    {
      label: firstFailing ? `Failing · ${firstFailing}` : 'Failing',
      count: failing.length,
      variant: failing.length ? ('rose' as const) : ('zinc' as const),
    },
    { label: 'Paused', count: paused, variant: 'zinc' as const },
  ];

  return (
    <section className="rounded-xl bg-card">
      <header className="flex items-center justify-between px-5 py-4">
        <h2 className="text-sm font-semibold">Source health</h2>
        <Link
          to="/app/watches"
          className="text-xs text-muted-foreground transition-colors hover:text-foreground"
        >
          {watches.length} watched
        </Link>
      </header>
      <ul>
        {rows.map((row) => (
          <li
            key={row.label}
            className="flex items-center justify-between gap-3 border-t px-5 py-3 text-sm"
          >
            <span className="truncate">{row.label}</span>
            <Badge variant={row.variant}>{row.count}</Badge>
          </li>
        ))}
      </ul>
    </section>
  );
}
