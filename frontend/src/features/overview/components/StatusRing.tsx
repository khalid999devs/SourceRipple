import { cn } from '@/lib/utils';

interface StatusRingProps {
  tone: 'new' | 'investigating' | 'resolved' | 'idle';
  className?: string;
}

const TONE = {
  new: 'text-primary',
  investigating: 'text-amber',
  resolved: 'text-emerald',
  idle: 'text-subtle',
} as const;

/** Linear-style status glyph: an empty ring for new, half for in review, solid for done. */
export function StatusRing({ tone, className }: StatusRingProps) {
  return (
    <svg
      viewBox="0 0 14 14"
      aria-hidden="true"
      className={cn('size-3.5 shrink-0', TONE[tone], className)}
    >
      <circle cx="7" cy="7" r="6" fill="none" stroke="currentColor" strokeWidth="1.5" />
      {tone === 'investigating' && <path d="M7 3a4 4 0 0 1 0 8z" fill="currentColor" />}
      {tone === 'resolved' && <circle cx="7" cy="7" r="4" fill="currentColor" />}
    </svg>
  );
}
