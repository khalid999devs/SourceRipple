import { useId, type SVGProps } from 'react';

interface BrandIconProps extends SVGProps<SVGSVGElement> {
  size?: number;
}

export function BrandIcon({ size = 22, ...props }: BrandIconProps) {
  const gradient = `brand-${useId().replace(/[^a-zA-Z0-9_-]/g, '')}`;
  const stroke = `url(#${gradient})`;

  return (
    <svg viewBox="0 0 24 24" fill="none" width={size} height={size} aria-hidden="true" {...props}>
      <defs>
        <linearGradient id={gradient} x1="2" y1="2" x2="22" y2="22" gradientUnits="userSpaceOnUse">
          <stop stopColor="var(--primary)" />
          <stop offset="1" stopColor="var(--violet)" />
        </linearGradient>
      </defs>
      <circle cx="12" cy="12" r="2.6" fill={stroke} />
      <circle cx="12" cy="12" r="6.2" stroke={stroke} strokeWidth="1.6" opacity="0.85" />
      <path
        d="M12 2.2a9.8 9.8 0 0 1 9.8 9.8"
        stroke={stroke}
        strokeWidth="1.6"
        strokeLinecap="round"
        opacity="0.5"
      />
      <path
        d="M12 21.8A9.8 9.8 0 0 1 2.2 12"
        stroke={stroke}
        strokeWidth="1.6"
        strokeLinecap="round"
        opacity="0.5"
      />
    </svg>
  );
}
