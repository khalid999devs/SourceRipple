import { KeyRound, Plus } from 'lucide-react';
import { useState } from 'react';
import { Link } from 'react-router';

import { CopyButton } from '@/components/shared/data/CopyButton';
import { DataState } from '@/components/shared/data/DataState';
import { RelativeTime } from '@/components/shared/data/RelativeTime';
import { RoleGate } from '@/components/shared/data/RoleGate';
import { StatusBadge } from '@/components/shared/data/StatusBadge';
import { Badge } from '@/components/ui/display/badge';
import { Button } from '@/components/ui/form/button';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/overlay/dialog';
import type { Role } from '@/lib/roles';

import { type ApiKeyItem, useRevokeApiKey } from '../api';
import { ApiKeyCreateDialog, ApiKeyRevealDialog } from './ApiKeyDialogs';

interface ProjectOption {
  id: string;
  name: string;
}

interface ApiKeysTabProps {
  projects: ProjectOption[];
  selectedProjectId: string;
  apiKeys: ApiKeyItem[];
  isLoading: boolean;
  isError: boolean;
  errorMessage?: string;
  onRetry: () => void;
  roles: readonly Role[] | undefined;
}

export function ApiKeysTab({
  projects,
  selectedProjectId,
  apiKeys,
  isLoading,
  isError,
  errorMessage,
  onRetry,
  roles,
}: ApiKeysTabProps) {
  const [createOpen, setCreateOpen] = useState(false);
  const [revealedKey, setRevealedKey] = useState<ApiKeyItem | null>(null);
  const [confirmRevoke, setConfirmRevoke] = useState<ApiKeyItem | null>(null);
  const revokeKey = useRevokeApiKey();

  const origin =
    typeof window !== 'undefined' ? window.location.origin : 'https://app.sourceripple.io';
  const curlSnippet = `curl -H "Authorization: Bearer sr_XXXXXXXX_..." \\\n  ${origin}/api/v1/projects/${selectedProjectId || '<project-id>'}/impacts`;
  const projectNames = new Map(projects.map((item) => [item.id, item.name]));

  if (isLoading) {
    return <DataState kind="loading" />;
  }

  if (isError) {
    return (
      <DataState
        kind="error"
        title="Could not load API keys"
        detail={errorMessage ?? 'Please try again.'}
        onRetry={onRetry}
      />
    );
  }

  if (projects.length === 0) {
    return (
      <DataState
        kind="empty"
        title="Create a project first"
        detail="API keys are scoped to a project and grant read-only access for MCP clients."
        action={
          <Button asChild size="sm">
            <Link to="/app/projects">Go to projects</Link>
          </Button>
        }
      />
    );
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="text-[15px] font-semibold">Read-only API &amp; MCP keys</h2>
          <p className="text-xs text-muted-foreground">
            Keys authenticate <code className="font-mono">Authorization: Bearer sr_...</code>{' '}
            requests against a single project.
          </p>
        </div>
        <RoleGate role="MAINTAINER" roles={roles} explain>
          <Button type="button" size="sm" onClick={() => setCreateOpen(true)}>
            <Plus aria-hidden="true" />
            Create key
          </Button>
        </RoleGate>
      </div>

      {apiKeys.length === 0 ? (
        <DataState
          kind="empty"
          title="No API keys yet"
          detail="Create a read-only API key to connect Cursor, Claude Desktop, or scripts over MCP."
          action={
            <RoleGate role="MAINTAINER" roles={roles}>
              <Button type="button" size="sm" onClick={() => setCreateOpen(true)}>
                <KeyRound aria-hidden="true" />
                Create key
              </Button>
            </RoleGate>
          }
        />
      ) : (
        <div className="overflow-hidden rounded-xl border bg-card">
          <div className="overflow-x-auto">
            <table aria-label="API keys" className="w-full border-collapse text-left text-[13px]">
              <thead>
                <tr className="h-9 border-b font-mono text-[11px] text-subtle uppercase">
                  <th scope="col" className="px-4 font-normal">
                    Name
                  </th>
                  <th scope="col" className="px-4 font-normal">
                    Prefix
                  </th>
                  <th scope="col" className="px-4 font-normal">
                    Project
                  </th>
                  <th scope="col" className="px-4 font-normal">
                    Scopes
                  </th>
                  <th scope="col" className="px-4 font-normal">
                    Last used
                  </th>
                  <th scope="col" className="px-4 font-normal">
                    Created
                  </th>
                  <th scope="col" className="px-4 font-normal">
                    Status
                  </th>
                  <th scope="col" className="px-4 text-right font-normal">
                    Actions
                  </th>
                </tr>
              </thead>
              <tbody>
                {apiKeys.map((item) => {
                  const revoked = Boolean(item.revokedAt);
                  return (
                    <tr key={item.id} className="h-12 border-b last:border-b-0 hover:bg-surface-2">
                      <td className="px-4 font-medium">{item.name}</td>
                      <td className="px-4">
                        <Badge variant="tag">{item.prefix}…</Badge>
                      </td>
                      <td className="px-4 text-xs text-muted-foreground">
                        {projectNames.get(item.projectId) ?? item.projectId}
                      </td>
                      <td className="px-4">
                        <div className="flex flex-wrap gap-1">
                          {item.scopes.map((scope) => (
                            <Badge key={scope} variant="tag">
                              {scope}
                            </Badge>
                          ))}
                        </div>
                      </td>
                      <td className="px-4 text-xs">
                        {item.lastUsedAt ? (
                          <RelativeTime at={item.lastUsedAt} />
                        ) : (
                          <span className="font-mono text-subtle">Never</span>
                        )}
                      </td>
                      <td className="px-4 text-xs">
                        <RelativeTime at={item.createdAt} />
                      </td>
                      <td className="px-4">
                        {revoked ? (
                          <Badge variant="zinc">Revoked</Badge>
                        ) : (
                          <StatusBadge status="ACTIVE" />
                        )}
                      </td>
                      <td className="px-4 text-right">
                        {!revoked && (
                          <RoleGate role="MAINTAINER" roles={roles} explain>
                            <Button
                              type="button"
                              variant="ghost"
                              size="sm"
                              className="text-rose hover:text-rose"
                              onClick={() => setConfirmRevoke(item)}
                            >
                              Revoke
                            </Button>
                          </RoleGate>
                        )}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </div>
      )}

      <section className="rounded-xl border bg-card p-4">
        <div className="flex items-center justify-between gap-2">
          <div>
            <h3 className="text-sm font-semibold">Using a key</h3>
            <p className="text-xs text-muted-foreground">
              Pass the key as a Bearer token on REST reads or your MCP client header.
            </p>
          </div>
          <CopyButton value={curlSnippet} label="Copy curl example" />
        </div>
        <pre className="mt-3 overflow-x-auto rounded-lg border bg-background p-3 font-mono text-xs leading-relaxed text-muted-foreground">
          {curlSnippet}
        </pre>
      </section>

      <ApiKeyCreateDialog
        open={createOpen}
        onOpenChange={setCreateOpen}
        projects={projects}
        defaultProjectId={selectedProjectId || projects[0]?.id || ''}
        onCreated={setRevealedKey}
      />

      <ApiKeyRevealDialog apiKey={revealedKey} onClose={() => setRevealedKey(null)} />

      <Dialog
        open={Boolean(confirmRevoke)}
        onOpenChange={(open) => !open && setConfirmRevoke(null)}
      >
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Revoke API key?</DialogTitle>
            <DialogDescription>
              Clients using{' '}
              <span className="font-medium text-foreground">{confirmRevoke?.name}</span> (
              <span className="font-mono">{confirmRevoke?.prefix}…</span>) will lose access
              immediately.
            </DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <Button type="button" variant="ghost" onClick={() => setConfirmRevoke(null)}>
              Cancel
            </Button>
            <Button
              type="button"
              variant="destructive"
              disabled={revokeKey.isPending || !confirmRevoke}
              onClick={() => {
                if (!confirmRevoke) return;
                revokeKey.mutate(
                  { id: confirmRevoke.id, projectId: confirmRevoke.projectId },
                  { onSuccess: () => setConfirmRevoke(null) },
                );
              }}
            >
              {revokeKey.isPending ? 'Revoking…' : 'Revoke key'}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  );
}
