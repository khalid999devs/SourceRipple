import { cva, type VariantProps } from 'class-variance-authority';

export const buttonVariants = cva(
  'inline-flex shrink-0 items-center justify-center gap-2 rounded-md text-sm font-medium whitespace-nowrap transition-colors duration-150 ease-out outline-none focus-visible:ring-2 focus-visible:ring-ring disabled:pointer-events-none disabled:opacity-50 [&_svg]:size-4 [&_svg]:shrink-0',
  {
    variants: {
      variant: {
        default: 'bg-primary-solid text-primary-foreground hover:bg-primary-solid-hover',
        gradient: 'bg-ripple-gradient text-white hover:brightness-110',
        inverse: 'bg-foreground text-background hover:bg-foreground/90',
        secondary: 'border border-border-strong bg-surface-2 text-foreground hover:bg-surface-3',
        ghost: 'text-muted-foreground hover:bg-surface-2 hover:text-foreground',
        outline: 'border border-border bg-transparent hover:bg-surface-2',
        destructive: 'bg-destructive text-white hover:bg-destructive/90',
        link: 'text-primary underline-offset-4 hover:underline',
      },
      size: {
        default: 'h-9 px-4 py-2',
        sm: 'h-8 px-3',
        md: 'h-[32px] gap-1.5 px-[12px] text-[13px]',
        lg: 'h-10 px-6',
        xl: 'h-[44px] gap-1.5 px-[20px] text-[15px]',
        icon: 'size-9',
      },
      shape: {
        default: '',
        pill: 'rounded-full',
      },
    },
    defaultVariants: {
      variant: 'default',
      size: 'default',
      shape: 'default',
    },
  },
);

export type ButtonVariantProps = VariantProps<typeof buttonVariants>;
