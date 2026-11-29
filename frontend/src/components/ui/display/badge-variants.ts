import { cva, type VariantProps } from 'class-variance-authority';

const STATUS =
  "h-[22px] gap-1.5 rounded-full border-transparent px-2 py-0 font-mono text-[11px] tracking-[0.02em] before:size-1.5 before:rounded-full before:bg-current before:content-['']";

export const badgeVariants = cva(
  'inline-flex w-fit shrink-0 items-center justify-center gap-1 overflow-hidden rounded-md border px-2 py-0.5 text-xs font-medium whitespace-nowrap [&>svg]:pointer-events-none [&>svg]:size-3',
  {
    variants: {
      variant: {
        default: 'border-transparent bg-primary/15 text-primary',
        secondary: 'border-transparent bg-surface-2 text-foreground',
        accent: 'border-transparent bg-accent/15 text-accent',
        destructive: 'border-transparent bg-destructive/15 text-destructive',
        outline: 'text-muted-foreground',
        tag: 'h-[20px] rounded-[4px] border-transparent bg-surface-3 px-1.5 py-0 font-mono text-[11px] text-muted-foreground',
        amber: `${STATUS} bg-amber/12 text-amber`,
        sky: `${STATUS} bg-sky/12 text-sky`,
        emerald: `${STATUS} bg-emerald/12 text-emerald`,
        rose: `${STATUS} bg-rose/12 text-rose`,
        zinc: `${STATUS} bg-zinc/12 text-zinc`,
        orange: `${STATUS} bg-orange/10 text-orange outline-1 -outline-offset-1 outline-orange/60 outline-dashed`,
      },
    },
    defaultVariants: {
      variant: 'default',
    },
  },
);

export type BadgeVariantProps = VariantProps<typeof badgeVariants>;
