import { cva, type VariantProps } from 'class-variance-authority';

const STATUS =
  "h-[22px] gap-1.5 rounded-full border-transparent px-2 py-0 font-mono text-[11px] tracking-[0.02em] before:size-1.5 before:rounded-full before:bg-current before:content-[''] workspace:h-6 workspace:px-2.5 workspace:font-sans workspace:font-semibold workspace:tracking-normal workspace:before:hidden";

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
        amber: `${STATUS} bg-amber/12 text-amber workspace:bg-pill-amber workspace:text-on-pill-amber`,
        sky: `${STATUS} bg-sky/12 text-sky workspace:bg-pill-sky workspace:text-on-pill-sky`,
        emerald: `${STATUS} bg-emerald/12 text-emerald workspace:bg-pill-emerald workspace:text-on-pill-emerald`,
        rose: `${STATUS} bg-rose/12 text-rose workspace:bg-pill-rose workspace:text-on-pill-rose`,
        zinc: `${STATUS} bg-zinc/12 text-zinc workspace:bg-surface-3 workspace:text-foreground`,
        orange: `${STATUS} bg-orange/10 text-orange outline-1 -outline-offset-1 outline-orange/60 outline-dashed`,
      },
    },
    defaultVariants: {
      variant: 'default',
    },
  },
);

export type BadgeVariantProps = VariantProps<typeof badgeVariants>;
