import type { CSSProperties } from 'react';
import { Toaster as Sonner, type ToasterProps } from 'sonner';

import { useResolvedTheme } from '@/hooks/useTheme';

const TOKEN_STYLE = {
  '--normal-bg': 'var(--popover)',
  '--normal-text': 'var(--popover-foreground)',
  '--normal-border': 'var(--border)',
} as CSSProperties;

export function Toaster(props: ToasterProps) {
  const theme = useResolvedTheme();
  return <Sonner theme={theme} position="bottom-right" style={TOKEN_STYLE} {...props} />;
}
