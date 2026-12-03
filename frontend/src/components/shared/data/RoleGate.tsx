import { cloneElement, type ReactElement } from 'react';

import { Tooltip, TooltipContent, TooltipTrigger } from '@/components/ui/overlay/tooltip';
import { hasRole, type Role } from '@/lib/roles';

type Action = ReactElement<{ disabled?: boolean; tabIndex?: number; 'aria-disabled'?: boolean }>;

export function RoleGate({
  children,
  role,
  roles,
  explain = false,
}: {
  children: Action;
  role: Role;
  roles: readonly Role[] | undefined;
  explain?: boolean;
}) {
  if (hasRole(roles, role)) return children;
  if (!explain) return null;

  return (
    <Tooltip>
      <TooltipTrigger asChild>
        <span
          tabIndex={0}
          aria-label={`Requires ${role}`}
          className="inline-flex"
          onClickCapture={(event) => {
            event.preventDefault();
            event.stopPropagation();
          }}
        >
          {cloneElement(children, { disabled: true, 'aria-disabled': true, tabIndex: -1 })}
        </span>
      </TooltipTrigger>
      <TooltipContent>Requires {role}</TooltipContent>
    </Tooltip>
  );
}
