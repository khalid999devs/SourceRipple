import { Badge } from '@/components/ui/display/badge';
import type { BadgeVariantProps } from '@/components/ui/display/badge-variants';

const variants = {
  NEW: 'amber',
  MODIFIED: 'amber',
  CHANGED: 'amber',
  RETRYING: 'amber',
  INVESTIGATING: 'sky',
  CHECKING: 'sky',
  DELIVERING: 'sky',
  RESOLVED: 'emerald',
  ACTIVE: 'emerald',
  ADDED: 'emerald',
  DELIVERED: 'emerald',
  BASELINE: 'emerald',
  ERROR: 'rose',
  REMOVED: 'rose',
  FAILED: 'rose',
  FAILED_RETRYABLE: 'rose',
  FAILED_PERMANENT: 'rose',
  BLOCKED: 'rose',
  DISMISSED: 'zinc',
  PAUSED: 'zinc',
  PAUSED_BY_ADMIN: 'zinc',
  INACTIVE: 'zinc',
  UNSUPPORTED: 'zinc',
  UNCHANGED: 'zinc',
  NOT_MODIFIED: 'zinc',
  QUEUED: 'zinc',
  UNCERTAIN: 'orange',
} satisfies Record<string, BadgeVariantProps['variant']>;

type Status = keyof typeof variants | 'MATCHED';

export function StatusBadge({ status, count }: { status: Status; count?: number }) {
  if (status === 'MATCHED') return null;
  const label =
    status === 'UNCHANGED' || status === 'NOT_MODIFIED'
      ? 'NO CHANGE'
      : status === 'FAILED_RETRYABLE' || status === 'FAILED_PERMANENT'
        ? 'FAILED'
        : status.replaceAll('_', ' ');
  const text = label.charAt(0) + label.slice(1).toLowerCase();

  return (
    <Badge variant={variants[status]}>
      {count === undefined ? text : `${count} ${label.toLowerCase()}`}
    </Badge>
  );
}
