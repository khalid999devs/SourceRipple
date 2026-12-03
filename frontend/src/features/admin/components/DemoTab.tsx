import { ArrowUpRight, CheckCircle2, XCircle } from 'lucide-react';

import { CopyButton } from '@/components/shared/data/CopyButton';
import { DataState } from '@/components/shared/data/DataState';
import { RelativeTime } from '@/components/shared/data/RelativeTime';
import { StatusBadge } from '@/components/shared/data/StatusBadge';
import { Badge } from '@/components/ui/display/badge';
import { Button } from '@/components/ui/form/button';
import { cn } from '@/lib/utils';

import { useDemoFixture, useDemoReceiverEvents, useSwitchDemoFixture } from '../api';

const FIXTURE_PAGES = [
  {
    path: '/demo/vendor/payments',
    v2Summary: 'Parameters renamed (customer_reference, amount); footer updated',
    changedInV2: true,
  },
  {
    path: '/demo/vendor/feed.xml',
    v2Summary: 'Adds scheduled maintenance notice entry',
    changedInV2: true,
  },
  {
    path: '/demo/vendor/nutrition',
    v2Summary: 'Same content as v1 (verifies unchanged detection)',
    changedInV2: false,
  },
] as const;

export function DemoTab() {
  const fixture = useDemoFixture();
  const events = useDemoReceiverEvents(fixture.isSuccess);
  const switchVersion = useSwitchDemoFixture();

  const origin =
    typeof window !== 'undefined' ? window.location.origin : 'https://app.sourceripple.io';
  const receiverUrl = `${origin}/demo/receiver`;
  const activeVersion = fixture.data?.version ?? 'v1';

  if (fixture.isLoading) {
    return <DataState kind="loading" />;
  }

  if (fixture.isError) {
    return (
      <DataState
        kind="empty"
        title="Demo mode is disabled"
        detail="Enable sourceripple.demo.enabled=true on the backend to switch vendor fixture versions and inspect signed demo webhook deliveries."
      />
    );
  }

  return (
    <div className="space-y-6">
      <div className="grid gap-4 lg:grid-cols-12">
        <section className="rounded-xl border bg-card p-4 lg:col-span-4">
          <h2 className="text-sm font-semibold">Fixture version</h2>
          <div className="mt-4 inline-flex rounded-lg border bg-surface-1 p-1">
            {(['v1', 'v2'] as const).map((version) => {
              const selected = activeVersion === version;
              return (
                <Button
                  key={version}
                  type="button"
                  size="sm"
                  variant={selected ? 'secondary' : 'ghost'}
                  disabled={switchVersion.isPending}
                  aria-pressed={selected}
                  onClick={() => switchVersion.mutate(version)}
                  className="font-mono"
                >
                  {version}
                </Button>
              );
            })}
          </div>
          <p className="mt-3 text-xs leading-relaxed text-muted-foreground">
            Takes effect on the next fetch. Run{' '}
            <span className="font-medium text-foreground">Check now</span> on the demo Payments API
            docs watch to generate diff and impact records without calling external sites.
          </p>
        </section>

        <section className="overflow-hidden rounded-xl border bg-card lg:col-span-8">
          <div className="border-b px-4 py-3">
            <h2 className="text-sm font-semibold">Fixture pages</h2>
          </div>
          <div className="overflow-x-auto">
            <table className="w-full border-collapse text-left text-[13px]">
              <thead>
                <tr className="h-9 border-b font-mono text-[11px] text-subtle uppercase">
                  <th scope="col" className="px-4 font-normal">
                    Page
                  </th>
                  <th scope="col" className="px-4 font-normal">
                    Served in v2
                  </th>
                  <th scope="col" className="px-4 text-right font-normal">
                    Since v1
                  </th>
                </tr>
              </thead>
              <tbody>
                {FIXTURE_PAGES.map((page) => (
                  <tr key={page.path} className="h-12 border-b last:border-b-0 hover:bg-surface-2">
                    <td className="px-4">
                      <a
                        href={page.path}
                        target="_blank"
                        rel="noreferrer"
                        className="inline-flex items-center gap-1 font-mono text-xs text-primary hover:underline"
                      >
                        {page.path}
                        <ArrowUpRight aria-hidden="true" className="size-3.5" />
                      </a>
                    </td>
                    <td className="px-4 text-xs text-muted-foreground">{page.v2Summary}</td>
                    <td className="px-4 text-right">
                      <StatusBadge status={page.changedInV2 ? 'CHANGED' : 'UNCHANGED'} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </section>
      </div>

      <section className="overflow-hidden rounded-xl border bg-card">
        <div className="flex flex-wrap items-center justify-between gap-3 border-b px-4 py-3">
          <div className="flex flex-wrap items-center gap-2">
            <h2 className="text-sm font-semibold">Receiver events</h2>
            <code className="rounded bg-surface-2 px-2 py-0.5 font-mono text-xs text-muted-foreground">
              POST /demo/receiver
            </code>
            <CopyButton value={receiverUrl} label="Copy demo receiver URL" />
          </div>
          <span className="font-mono text-xs text-muted-foreground">Keeps the last 50</span>
        </div>

        {events.isLoading ? (
          <div className="p-4">
            <DataState kind="loading" />
          </div>
        ) : events.isError ? (
          <div className="p-4">
            <DataState
              kind="error"
              title="Could not load receiver events"
              detail={events.error instanceof Error ? events.error.message : 'Please try again.'}
              onRetry={() => void events.refetch()}
            />
          </div>
        ) : (events.data?.length ?? 0) === 0 ? (
          <div className="p-4">
            <DataState
              kind="empty"
              title="No receiver deliveries yet"
              detail="Send a test webhook to /demo/receiver or switch fixtures to v2 and run Check now."
            />
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table
              aria-label="Demo receiver events"
              className="w-full border-collapse text-left text-[13px]"
            >
              <thead>
                <tr className="h-9 border-b font-mono text-[11px] text-subtle uppercase">
                  <th scope="col" className="px-4 font-normal">
                    Event ID
                  </th>
                  <th scope="col" className="px-4 font-normal">
                    Signature
                  </th>
                  <th scope="col" className="px-4 font-normal">
                    Verification
                  </th>
                  <th scope="col" className="px-4 text-right font-normal">
                    Received
                  </th>
                </tr>
              </thead>
              <tbody>
                {(events.data ?? []).map((item) => (
                  <tr
                    key={item.eventId}
                    className="h-11 border-b last:border-b-0 hover:bg-surface-2"
                  >
                    <td className="px-4 font-mono text-xs">{item.eventId}</td>
                    <td className="px-4">
                      <span
                        className={cn(
                          'inline-flex items-center gap-1.5 text-xs font-medium',
                          item.signatureValid ? 'text-emerald' : 'text-rose',
                        )}
                      >
                        {item.signatureValid ? (
                          <CheckCircle2 aria-hidden="true" className="size-3.5" />
                        ) : (
                          <XCircle aria-hidden="true" className="size-3.5" />
                        )}
                        {item.signatureValid ? 'Valid' : 'Invalid'}
                      </span>
                    </td>
                    <td className="px-4">
                      <Badge variant="tag">{item.verification}</Badge>
                    </td>
                    <td className="px-4 text-right text-xs">
                      <RelativeTime at={item.receivedAt} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </div>
  );
}
