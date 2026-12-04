import { useQuery } from '@tanstack/react-query';
import type { ColumnDef } from '@tanstack/react-table';
import { MoreHorizontal, Search } from 'lucide-react';
import { useState } from 'react';

import { DataState } from '@/components/shared/data/DataState';
import { DataTable } from '@/components/shared/data/DataTable';
import { RelativeTime } from '@/components/shared/data/RelativeTime';
import { StatusBadge } from '@/components/shared/data/StatusBadge';
import { Badge } from '@/components/ui/display/badge';
import { Button } from '@/components/ui/form/button';
import { Input } from '@/components/ui/form/input';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/overlay/dialog';
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from '@/components/ui/overlay/dropdown-menu';
import { useMe } from '@/features/auth/api';
import { ROLES, type Role } from '@/lib/roles';

import { type AdminUser, adminUsersQuery, useReplaceUserRoles, useUpdateUserEnabled } from '../api';

function roleLabel(role: string) {
  return role.slice(0, 1) + role.slice(1).toLowerCase();
}

function initials(name?: string, email?: string) {
  const source = (name || email || '?').trim();
  const parts = source.split(/\s+/);
  if (parts.length >= 2) {
    return `${parts[0]?.[0] ?? ''}${parts[1]?.[0] ?? ''}`.toUpperCase();
  }
  return source.slice(0, 2).toUpperCase();
}

export function UsersTab() {
  const { data: me } = useMe();
  const [search, setSearch] = useState('');
  const [roleFilter, setRoleFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [page, setPage] = useState(0);
  const [editingRolesUser, setEditingRolesUser] = useState<AdminUser | null>(null);
  const [selectedRoles, setSelectedRoles] = useState<Role[]>([]);

  const users = useQuery(adminUsersQuery(search, page, 20));
  const toggleEnabled = useUpdateUserEnabled();
  const replaceRoles = useReplaceUserRoles();

  const rawRows = users.data?.items ?? [];
  const filteredRows = rawRows.filter((item) => {
    if (roleFilter && !item.roles?.includes(roleFilter as Role)) return false;
    if (statusFilter === 'ENABLED' && !item.enabled) return false;
    if (statusFilter === 'DISABLED' && item.enabled) return false;
    return true;
  });

  const columns: ColumnDef<AdminUser>[] = [
    {
      id: 'user',
      header: 'User',
      cell: ({ row }) => {
        const user = row.original;
        const isSelf = user.id === me?.user?.id;
        return (
          <div className="flex items-center gap-3 py-1">
            <span
              aria-hidden="true"
              className="grid size-8 shrink-0 place-items-center rounded-full bg-surface-2 font-mono text-[11px] font-medium text-muted-foreground"
            >
              {initials(user.displayName, user.email)}
            </span>
            <div className="min-w-0">
              <div className="flex items-center gap-1.5">
                <span className="truncate font-medium">{user.displayName || user.email}</span>
                {isSelf && <Badge variant="tag">You</Badge>}
              </div>
              <p className="truncate text-xs text-muted-foreground">{user.email}</p>
            </div>
          </div>
        );
      },
    },
    {
      id: 'roles',
      header: 'Roles',
      cell: ({ row }) => (
        <div className="flex flex-wrap gap-1.5">
          {(row.original.roles ?? []).map((role) => (
            <Badge key={role} variant="tag">
              {roleLabel(role)}
            </Badge>
          ))}
        </div>
      ),
    },
    {
      id: 'status',
      header: 'Status',
      cell: ({ row }) => <StatusBadge status={row.original.enabled ? 'ACTIVE' : 'INACTIVE'} />,
    },
    {
      id: 'lastLogin',
      header: 'Last login',
      cell: ({ row }) => (
        <span className="text-xs">
          <RelativeTime at={row.original.lastLoginAt} />
        </span>
      ),
    },
    {
      id: 'joined',
      header: 'Joined',
      cell: ({ row }) => (
        <span className="text-xs">
          <RelativeTime at={row.original.createdAt} />
        </span>
      ),
    },
    {
      id: 'actions',
      header: '',
      cell: ({ row }) => {
        const user = row.original;
        const isSelf = user.id === me?.user?.id;
        return (
          <div className="text-right">
            <DropdownMenu>
              <DropdownMenuTrigger asChild>
                <Button type="button" variant="ghost" size="icon" aria-label="User actions">
                  <MoreHorizontal aria-hidden="true" />
                </Button>
              </DropdownMenuTrigger>
              <DropdownMenuContent align="end">
                <DropdownMenuItem
                  onSelect={() => {
                    setEditingRolesUser(user);
                    setSelectedRoles((user.roles as Role[]) ?? ['REVIEWER']);
                  }}
                >
                  Edit roles
                </DropdownMenuItem>
                <DropdownMenuItem
                  disabled={isSelf || !user.id}
                  onSelect={() => {
                    if (!user.id || isSelf) return;
                    toggleEnabled.mutate({ userId: user.id, enabled: !user.enabled });
                  }}
                >
                  {user.enabled ? 'Disable user' : 'Enable user'}
                </DropdownMenuItem>
              </DropdownMenuContent>
            </DropdownMenu>
          </div>
        );
      },
    },
  ];

  function toggleRole(role: Role) {
    setSelectedRoles((current) =>
      current.includes(role) ? current.filter((item) => item !== role) : [...current, role],
    );
  }

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex flex-wrap items-center gap-2">
          <div className="relative w-64">
            <Search
              aria-hidden="true"
              className="pointer-events-none absolute top-1/2 left-3 size-3.5 -translate-y-1/2 text-muted-foreground"
            />
            <Input
              type="search"
              value={search}
              onChange={(event) => {
                setSearch(event.target.value);
                setPage(0);
              }}
              placeholder="Search by name or email"
              className="h-9 pl-8 text-xs"
            />
          </div>

          <select
            aria-label="Filter by role"
            value={roleFilter}
            onChange={(event) => setRoleFilter(event.target.value)}
            className="h-9 rounded-md border border-input bg-card px-2.5 text-xs outline-none focus-visible:border-primary"
          >
            <option value="">All roles</option>
            {ROLES.map((role) => (
              <option key={role} value={role}>
                {roleLabel(role)}
              </option>
            ))}
          </select>

          <select
            aria-label="Filter by status"
            value={statusFilter}
            onChange={(event) => setStatusFilter(event.target.value)}
            className="h-9 rounded-md border border-input bg-card px-2.5 text-xs outline-none focus-visible:border-primary"
          >
            <option value="">All statuses</option>
            <option value="ENABLED">Enabled</option>
            <option value="DISABLED">Disabled</option>
          </select>
        </div>

        <span className="font-mono text-xs text-muted-foreground">
          {users.data?.totalItems ?? 0} users
        </span>
      </div>

      {users.isLoading ? (
        <DataState kind="loading" />
      ) : users.isError ? (
        <DataState
          kind="error"
          title="Could not load users"
          detail={users.error instanceof Error ? users.error.message : 'Please try again.'}
          onRetry={() => void users.refetch()}
        />
      ) : (
        <DataTable
          rows={filteredRows}
          columns={columns}
          rowId={(row) => row.id ?? row.email ?? ''}
          page={page}
          size={20}
          totalItems={
            roleFilter || statusFilter ? filteredRows.length : (users.data?.totalItems ?? 0)
          }
          onPageChange={setPage}
          label="Users"
          empty={
            <DataState
              kind="empty"
              title="No matching users"
              detail="Adjust your search query or filters to view accounts."
            />
          }
        />
      )}

      <Dialog
        open={Boolean(editingRolesUser)}
        onOpenChange={(open) => !open && setEditingRolesUser(null)}
      >
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Edit roles</DialogTitle>
            <DialogDescription>
              Update global roles for{' '}
              <span className="font-medium text-foreground">
                {editingRolesUser?.displayName || editingRolesUser?.email}
              </span>
              . At least one role must remain assigned.
            </DialogDescription>
          </DialogHeader>

          <div className="grid gap-2 rounded-lg border bg-card p-3">
            {ROLES.map((role) => {
              const isSelfAdmin = editingRolesUser?.id === me?.user?.id && role === 'ADMIN';
              return (
                <label
                  key={role}
                  className="flex cursor-pointer items-center justify-between gap-2 text-sm"
                >
                  <span className="flex items-center gap-2.5">
                    <input
                      type="checkbox"
                      checked={selectedRoles.includes(role)}
                      disabled={isSelfAdmin}
                      onChange={() => toggleRole(role)}
                      className="size-4 accent-[var(--primary)]"
                    />
                    <span>{roleLabel(role)}</span>
                  </span>
                  {isSelfAdmin && (
                    <span className="text-[11px] text-muted-foreground">Required on self</span>
                  )}
                </label>
              );
            })}
          </div>

          <DialogFooter>
            <Button type="button" variant="ghost" onClick={() => setEditingRolesUser(null)}>
              Cancel
            </Button>
            <Button
              type="button"
              disabled={
                selectedRoles.length === 0 || replaceRoles.isPending || !editingRolesUser?.id
              }
              onClick={() => {
                if (!editingRolesUser?.id) return;
                replaceRoles.mutate(
                  { userId: editingRolesUser.id, roles: selectedRoles },
                  { onSuccess: () => setEditingRolesUser(null) },
                );
              }}
            >
              {replaceRoles.isPending ? 'Saving…' : 'Save roles'}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  );
}
