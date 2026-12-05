import { ArrowUpRight, ChevronDown, ChevronUp } from 'lucide-react';
import { Link } from 'react-router';

import { CopyButton } from '@/components/shared/data/CopyButton';
import { RelativeTime } from '@/components/shared/data/RelativeTime';
import { StatusBadge } from '@/components/shared/data/StatusBadge';
import { Button } from '@/components/ui/form/button';
import {
  Sheet,
  SheetContent,
  SheetDescription,
  SheetFooter,
  SheetHeader,
  SheetTitle,
} from '@/components/ui/overlay/sheet';

import type { WebhookDelivery, WebhookEndpoint } from '../api';

interface DeliverySheetProps {
  delivery: WebhookDelivery;
  webhook?: WebhookEndpoint;
  close: () => void;
  previous?: () => void;
  next?: () => void;
}

export function DeliverySheet({ delivery, webhook, close, previous, next }: DeliverySheetProps) {
  const payloadJson = JSON.stringify(delivery.payload ?? {}, null, 2);

  return (
    <Sheet
      open
      onOpenChange={(open) => {
        if (!open) close();
      }}
    >
      <SheetContent
        className="w-full gap-0 sm:max-w-lg xl:top-[52px] xl:h-[calc(100dvh-52px)] xl:w-[580px] xl:max-w-none"
        overlayClassName="xl:top-[52px] xl:bg-transparent"
      >
        <SheetHeader className="border-b pr-12">
          <div className="flex flex-wrap items-center gap-2">
            <StatusBadge status={delivery.state} />
            <span className="font-mono text-xs text-muted-foreground">{delivery.eventType}</span>
          </div>
          <SheetTitle className="mt-1 font-mono text-sm break-all">{delivery.eventId}</SheetTitle>
          <SheetDescription>
            Attempt {delivery.attemptCount}
            {delivery.lastResponseCode !== null && ` · HTTP ${delivery.lastResponseCode}`}
          </SheetDescription>
        </SheetHeader>

        <div className="flex-1 space-y-5 overflow-y-auto p-4 text-[13px]">
          <dl className="grid grid-cols-2 gap-3 rounded-xl border bg-card p-3.5">
            <div>
              <dt className="font-mono text-[11px] text-subtle uppercase">Endpoint</dt>
              <dd className="mt-0.5 truncate font-mono text-xs">{webhook?.url ?? '—'}</dd>
            </div>
            <div>
              <dt className="font-mono text-[11px] text-subtle uppercase">Created</dt>
              <dd className="mt-0.5 text-xs">
                <RelativeTime at={delivery.createdAt} />
              </dd>
            </div>
            <div>
              <dt className="font-mono text-[11px] text-subtle uppercase">Delivered</dt>
              <dd className="mt-0.5 text-xs">
                <RelativeTime at={delivery.deliveredAt} />
              </dd>
            </div>
            <div>
              <dt className="font-mono text-[11px] text-subtle uppercase">Next attempt</dt>
              <dd className="mt-0.5 text-xs">
                <RelativeTime at={delivery.nextAttemptAt} />
              </dd>
            </div>
          </dl>

          {delivery.lastError && (
            <div className="rounded-lg border border-rose/35 bg-rose/10 px-3.5 py-2.5 text-xs text-rose">
              <p className="font-semibold">Last delivery error</p>
              <p className="mt-1 font-mono break-all">{delivery.lastError}</p>
            </div>
          )}

          {delivery.changeId && (
            <div className="flex items-center justify-between rounded-xl border bg-card px-3.5 py-2.5">
              <div>
                <p className="font-mono text-[11px] text-subtle uppercase">Linked change</p>
                <p className="mt-0.5 font-mono text-xs">{delivery.changeId}</p>
              </div>
              <Button asChild variant="secondary" size="sm">
                <Link
                  to={
                    webhook?.projectId
                      ? `/app/changes/${encodeURIComponent(delivery.changeId)}?project=${encodeURIComponent(webhook.projectId)}`
                      : `/app/changes/${encodeURIComponent(delivery.changeId)}`
                  }
                >
                  Open change
                  <ArrowUpRight aria-hidden="true" />
                </Link>
              </Button>
            </div>
          )}

          <div>
            <p className="mb-2 font-mono text-[11px] text-subtle uppercase">Signed headers</p>
            <pre className="overflow-x-auto rounded-xl border bg-card p-3 font-mono text-xs leading-relaxed text-muted-foreground">
              {`Content-Type: application/json\nX-SR-Event-Id: ${delivery.eventId}\nX-SR-Event-Type: ${delivery.eventType}\nX-SR-Timestamp: <unix-seconds>\nX-SR-Signature: v1=<hmac-sha256>`}
            </pre>
          </div>

          <div>
            <div className="mb-2 flex items-center justify-between">
              <p className="font-mono text-[11px] text-subtle uppercase">Payload</p>
              <CopyButton value={payloadJson} label="Copy payload" />
            </div>
            <pre className="max-h-80 overflow-auto rounded-xl border bg-card p-3 font-mono text-xs leading-relaxed">
              {payloadJson}
            </pre>
          </div>
        </div>

        <SheetFooter className="flex-row items-center justify-between border-t">
          <div className="flex items-center gap-1">
            <Button
              type="button"
              variant="outline"
              size="sm"
              disabled={!previous}
              onClick={previous}
              aria-label="Previous delivery"
            >
              <ChevronUp aria-hidden="true" />
              Prev
            </Button>
            <Button
              type="button"
              variant="outline"
              size="sm"
              disabled={!next}
              onClick={next}
              aria-label="Next delivery"
            >
              <ChevronDown aria-hidden="true" />
              Next
            </Button>
          </div>
          <Button type="button" variant="secondary" size="sm" onClick={close}>
            Close
          </Button>
        </SheetFooter>
      </SheetContent>
    </Sheet>
  );
}
