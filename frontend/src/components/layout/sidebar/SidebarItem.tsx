import type { LucideIcon } from 'lucide-react';
import type { ReactElement } from 'react';
import { NavLink } from 'react-router';

import { Tooltip, TooltipContent, TooltipTrigger } from '@/components/ui/overlay/tooltip';
import { cn } from '@/lib/utils';

const ITEM_CLASSES =
  'flex h-[30px] items-center gap-2.5 rounded-md px-2 text-[13px] text-foreground/80 transition-colors duration-150 hover:bg-surface-2 hover:text-foreground [&_svg]:text-muted-foreground';

const ACTIVE_CLASSES =
  'aria-[current=page]:bg-surface-3 aria-[current=page]:text-foreground aria-[current=page]:[&_svg]:text-foreground';

interface SidebarTooltipProps {
  label: string;
  collapsed: boolean;
  children: ReactElement;
}

export function SidebarTooltip({ label, collapsed, children }: SidebarTooltipProps) {
  if (!collapsed) {
    return children;
  }

  return (
    <Tooltip>
      <TooltipTrigger asChild>{children}</TooltipTrigger>
      <TooltipContent side="right">{label}</TooltipContent>
    </Tooltip>
  );
}

interface SidebarItemProps {
  label: string;
  icon: LucideIcon;
  collapsed: boolean;
  to: string;
  external?: boolean;
  end?: boolean;
  onNavigate?: () => void;
}

export function SidebarItem({
  label,
  icon: Icon,
  collapsed,
  to,
  external = false,
  end,
  onNavigate,
}: SidebarItemProps) {
  // A string, because the tooltip trigger joins class names and would break a className function.
  const className = cn(ITEM_CLASSES, ACTIVE_CLASSES, collapsed && 'justify-center px-0');
  const content = (
    <>
      <Icon aria-hidden strokeWidth={1.75} className="size-4 shrink-0" />
      <span className={cn('truncate', collapsed && 'sr-only')}>{label}</span>
    </>
  );

  return (
    <SidebarTooltip label={label} collapsed={collapsed}>
      {external ? (
        <a href={to} target="_blank" rel="noreferrer" className={className}>
          {content}
        </a>
      ) : (
        <NavLink to={to} end={end} onClick={onNavigate} className={className}>
          {content}
        </NavLink>
      )}
    </SidebarTooltip>
  );
}
