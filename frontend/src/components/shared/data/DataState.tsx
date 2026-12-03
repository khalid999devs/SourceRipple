import { CircleX, CodeXml, Lock, RefreshCw, ShieldBan, WifiOff } from 'lucide-react';
import type { ReactNode } from 'react';

import { Skeleton } from '@/components/ui/display/skeleton';
import { Button } from '@/components/ui/form/button';
import type { Role } from '@/lib/roles';

import { CopyButton } from './CopyButton';
import { StatusBadge } from './StatusBadge';

type State =
  | { kind: 'loading' }
  | { kind: 'empty'; title: string; detail: string; action?: ReactNode }
  | { kind: 'error'; title: string; detail: string; requestId?: string; onRetry: () => void }
  | { kind: 'forbidden'; role: Role }
  | { kind: 'blocked'; detail: string }
  | { kind: 'unsupported' }
  | { kind: 'uncertain'; detail: string }
  | { kind: 'offline'; detail: string; onRetry: () => void };

export function DataState(state: State) {
  if (state.kind === 'loading') {
    return (
      <div role="status" aria-label="Loading" className="space-y-5 rounded-xl border bg-card p-5">
        {[0, 1, 2].map((row) => (
          <div key={row} className="flex items-center gap-3" aria-hidden="true">
            <Skeleton className="h-5 w-14 rounded-full" />
            <Skeleton className={row === 2 ? 'h-2.5 w-3/5' : 'h-2.5 flex-1'} />
          </div>
        ))}
      </div>
    );
  }

  const content = {
    forbidden: [
      'This needs the ' + (state.kind === 'forbidden' ? state.role : '') + ' role',
      'Ask an admin to change your roles.',
    ],
    blocked: ["We can't fetch this address", state.kind === 'blocked' ? state.detail : ''],
    uncertain: ['Section may have moved', state.kind === 'uncertain' ? state.detail : ''],
    unsupported: [
      'This page needs JavaScript',
      "We read the HTML the server sends. Try the vendor's RSS feed or API reference instead.",
    ],
    offline: ["You're offline", state.kind === 'offline' ? state.detail : ''],
  };
  const [title, detail] = 'title' in state ? [state.title, state.detail] : content[state.kind];
  const Icon = {
    error: CircleX,
    forbidden: Lock,
    blocked: ShieldBan,
    unsupported: CodeXml,
    offline: WifiOff,
  }[state.kind as 'error' | 'forbidden' | 'blocked' | 'unsupported' | 'offline'];

  return (
    <div
      role={state.kind === 'error' ? 'alert' : 'status'}
      className="flex min-h-40 flex-col items-center justify-center gap-2 rounded-xl border bg-card p-5 text-center"
    >
      {Icon && (
        <Icon
          className={
            state.kind === 'error' || state.kind === 'blocked'
              ? 'size-5 text-rose'
              : 'size-5 text-muted-foreground'
          }
          aria-hidden="true"
        />
      )}
      {state.kind === 'uncertain' && <StatusBadge status="UNCERTAIN" />}
      {state.kind === 'empty' && (
        <span
          className="grid size-12 place-items-center rounded-full border border-primary/30"
          aria-hidden="true"
        >
          <span className="size-2.5 rounded-full bg-primary ring-8 ring-primary/15" />
        </span>
      )}
      <p className="text-[13px] font-semibold">{title}</p>
      <p className="max-w-80 text-xs text-muted-foreground">{detail}</p>
      {state.kind === 'blocked' && (
        <span className="font-mono text-xs text-muted-foreground">SOURCE_FETCH_BLOCKED</span>
      )}
      {state.kind === 'error' && state.requestId && (
        <span className="flex items-center font-mono text-xs text-muted-foreground">
          {state.requestId}
          <CopyButton value={state.requestId} label="Copy request ID" />
        </span>
      )}
      {'onRetry' in state && (
        <Button size="sm" variant="secondary" onClick={state.onRetry}>
          {state.kind === 'error' && <RefreshCw />}
          {state.kind === 'error' ? 'Retry' : 'Retry now'}
        </Button>
      )}
      {state.kind === 'empty' && state.action}
    </div>
  );
}
