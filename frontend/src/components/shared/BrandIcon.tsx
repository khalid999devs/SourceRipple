import type { SVGProps } from 'react';

interface BrandIconProps extends SVGProps<SVGSVGElement> {
  size?: number;
}

export function BrandIcon({ size = 22, className, ...props }: BrandIconProps) {
  return (
    <svg
      viewBox="0 0 24 24"
      fill="none"
      width={size}
      height={size}
      aria-label="SourceRipple"
      className={className}
      {...props}
    >
      <defs>
        <linearGradient id="sr-brand-grad" x1="2" y1="2" x2="22" y2="22" gradientUnits="userSpaceOnUse">
          <stop stopColor="#2dcbe3" />
          <stop offset="1" stopColor="#8d7cf7" />
        </linearGradient>
      </defs>
      <circle cx="12" cy="12" r="2.6" fill="url(#sr-brand-grad)" />
      <circle cx="12" cy="12" r="6.2" stroke="url(#sr-brand-grad)" strokeWidth="1.6" opacity="0.85" />
      <path
        d="M12 2.2a9.8 9.8 0 0 1 9.8 9.8"
        stroke="url(#sr-brand-grad)"
        strokeWidth="1.6"
        strokeLinecap="round"
        opacity="0.5"
      />
      <path
        d="M12 21.8A9.8 9.8 0 0 1 2.2 12"
        stroke="url(#sr-brand-grad)"
        strokeWidth="1.6"
        strokeLinecap="round"
        opacity="0.5"
      />
    </svg>
  );
}
