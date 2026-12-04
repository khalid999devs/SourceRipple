import { ArrowRight } from 'lucide-react';
import { Link } from 'react-router';

import { RelativeTime } from '@/components/shared/data/RelativeTime';
import type { components } from '@/lib/api/schema';
import { cn } from '@/lib/utils';

import { changeUrl, splitUrl, type Change } from '../api';

type Watch = components['schemas']['WatchResponse'];

function tone(watch: Watch) {
  if (watch.lastErrorCode || watch.status === 'ERROR') return 'bg-rose';
  if (watch.status !== 'ACTIVE') return 'bg-amber';
  return 'bg-emerald';
}

export function SourceHealth({ watches, latest }: { watches: Watch[]; latest?: Change }) {
  const sources = Array.from(new Map(watches.map((watch) => [watch.sourceId, watch])).values());
  const failing = sources.filter((watch) => watch.lastErrorCode).length;

  return (
    <div className="space-y-6">
      <section>
        <header className="mb-3 flex items-baseline justify-between">
          <h2 className="text-[13px] font-medium">Source health</h2>
          <Link
            to="/app/watches"
            className="text-xs text-subtle transition-colors duration-150 hover:text-foreground"
          >
            {failing ? `${failing} failing` : `${sources.length} watched`}
          </Link>
        </header>
        {sources.length === 0 ? (
          <p className="text-[13px] text-muted-foreground">No sources watched yet.</p>
        ) : (
          <ul className="space-y-0.5 text-[13px]">
            {sources.slice(0, 8).map((watch) => (
              <li key={watch.sourceId}>
                <Link
                  to={`/app/watches/${watch.watchId}`}
                  className="-mx-2 flex items-center gap-2.5 rounded-md px-2 py-2 transition-colors duration-150 hover:bg-surface-2"
                >
                  <span aria-hidden className={cn('size-2 shrink-0 rounded-full', tone(watch))} />
                  <span className="min-w-0 flex-1 truncate">
                    {splitUrl(watch.canonicalUrl).host}
                    <span className="text-muted-foreground">
                      {splitUrl(watch.canonicalUrl).path}
                    </span>
                  </span>
                  <span className="shrink-0 text-xs text-subtle">
                    {watch.lastErrorCode ? (
                      <span className="text-rose">
                        {watch.lastErrorCode.toLowerCase().replace(/_/g, ' ')}
                      </span>
                    ) : watch.lastCheckedAt ? (
                      <RelativeTime at={watch.lastCheckedAt} />
                    ) : (
                      'pending'
                    )}
                  </span>
                </Link>
              </li>
            ))}
          </ul>
        )}
      </section>

      {latest && (
        <section className="rounded-[10px] border bg-background p-4">
          <header className="flex items-baseline justify-between">
            <h2 className="text-[13px] font-medium">Latest change</h2>
            <span className="text-xs text-subtle">
              <RelativeTime at={latest.occurredAt} />
            </span>
          </header>
          <p className="mt-2 truncate text-[13px]">{splitUrl(latest.canonicalUrl).path}</p>
          <p className="truncate text-xs text-muted-foreground">
            {splitUrl(latest.canonicalUrl).host} · {latest.sectionsChanged ?? 0} changed{' '}
            {latest.sectionsChanged === 1 ? 'section' : 'sections'}
          </p>
          <Link
            to={changeUrl(latest)}
            className="mt-3 inline-flex items-center gap-1.5 text-xs text-muted-foreground transition-colors duration-150 hover:text-foreground"
          >
            Open the diff
            <ArrowRight aria-hidden className="size-3.5" />
          </Link>
        </section>
      )}
    </div>
  );
}
