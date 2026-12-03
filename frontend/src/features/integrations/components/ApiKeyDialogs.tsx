import { TriangleAlert } from 'lucide-react';
import { useState, type FormEvent } from 'react';

import { CopyButton } from '@/components/shared/data/CopyButton';
import { Badge } from '@/components/ui/display/badge';
import { Button } from '@/components/ui/form/button';
import { Input } from '@/components/ui/form/input';
import { Label } from '@/components/ui/form/label';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/overlay/dialog';

import { type ApiKeyItem, useCreateApiKey } from '../api';

interface ProjectOption {
  id: string;
  name: string;
}

interface ApiKeyCreateDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  projects: ProjectOption[];
  defaultProjectId: string;
  onCreated: (key: ApiKeyItem) => void;
}

export function ApiKeyCreateDialog({
  open,
  onOpenChange,
  projects,
  defaultProjectId,
  onCreated,
}: ApiKeyCreateDialogProps) {
  const createKey = useCreateApiKey();
  const [projectId, setProjectId] = useState(defaultProjectId);
  const [name, setName] = useState('');
  const [validationError, setValidationError] = useState<string | null>(null);

  const effectiveProjectId =
    projects.find((item) => item.id === projectId)?.id ?? projects[0]?.id ?? '';

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const trimmedName = name.trim();
    if (!effectiveProjectId) {
      setValidationError('Select a project first.');
      return;
    }
    if (!trimmedName || trimmedName.length > 100) {
      setValidationError('Enter a key name between 1 and 100 characters.');
      return;
    }

    setValidationError(null);
    const created = await createKey.mutateAsync({
      projectId: effectiveProjectId,
      name: trimmedName,
    });
    setName('');
    onOpenChange(false);
    onCreated(created);
  }

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>Create API key</DialogTitle>
          <DialogDescription>
            Keys are scoped to one project with read-only permissions for MCP clients and scripts.
          </DialogDescription>
        </DialogHeader>

        <form onSubmit={(event) => void submit(event)} className="grid gap-4">
          {projects.length > 1 && (
            <div className="grid gap-1.5">
              <Label htmlFor="apikey-project">Project</Label>
              <select
                id="apikey-project"
                value={effectiveProjectId}
                onChange={(event) => setProjectId(event.target.value)}
                className="h-9 rounded-md border bg-input px-3 text-sm outline-none focus-visible:border-primary"
              >
                {projects.map((project) => (
                  <option key={project.id} value={project.id}>
                    {project.name}
                  </option>
                ))}
              </select>
            </div>
          )}

          <div className="grid gap-1.5">
            <Label htmlFor="apikey-name">Key name</Label>
            <Input
              id="apikey-name"
              type="text"
              required
              maxLength={100}
              value={name}
              onChange={(event) => setName(event.target.value)}
              placeholder="Cursor local agent"
            />
          </div>

          <div className="flex items-center justify-between rounded-lg border bg-card px-3 py-2.5 text-xs">
            <span className="text-muted-foreground">Permissions</span>
            <Badge variant="tag">READ</Badge>
          </div>

          {validationError && <p className="text-xs text-rose">{validationError}</p>}

          <DialogFooter>
            <Button type="button" variant="ghost" onClick={() => onOpenChange(false)}>
              Cancel
            </Button>
            <Button type="submit" disabled={createKey.isPending}>
              {createKey.isPending ? 'Creating…' : 'Create key'}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}

interface ApiKeyRevealDialogProps {
  apiKey: ApiKeyItem | null;
  onClose: () => void;
}

export function ApiKeyRevealDialog({ apiKey, onClose }: ApiKeyRevealDialogProps) {
  const [stored, setStored] = useState(false);

  return (
    <Dialog
      open={Boolean(apiKey?.key)}
      onOpenChange={(open) => {
        if (!open && stored) {
          setStored(false);
          onClose();
        }
      }}
    >
      <DialogContent>
        <DialogHeader>
          <DialogTitle>Save your API key</DialogTitle>
          <DialogDescription>
            Store <span className="font-medium text-foreground">{apiKey?.name}</span> in your
            password manager or MCP client configuration.
          </DialogDescription>
        </DialogHeader>

        <div className="flex items-start gap-2.5 rounded-lg border border-amber/35 bg-amber/10 p-3 text-xs text-amber">
          <TriangleAlert aria-hidden="true" className="mt-0.5 size-4 shrink-0" />
          <p>Copy this key now. We cannot display it again once you close this dialog.</p>
        </div>

        <div className="flex items-center justify-between gap-2 rounded-lg border bg-card px-3 py-2">
          <code className="overflow-x-auto font-mono text-xs break-all">{apiKey?.key ?? ''}</code>
          {apiKey?.key && <CopyButton value={apiKey.key} label="Copy API key" />}
        </div>

        <label className="flex cursor-pointer items-center gap-2 text-sm">
          <input
            type="checkbox"
            checked={stored}
            onChange={(event) => setStored(event.target.checked)}
            className="size-4 accent-[var(--primary)]"
          />
          <span>I&apos;ve stored this key</span>
        </label>

        <DialogFooter>
          <Button
            type="button"
            disabled={!stored}
            onClick={() => {
              setStored(false);
              onClose();
            }}
          >
            Done
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
