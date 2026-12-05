import { TriangleAlert } from 'lucide-react';
import { useState, type FormEvent } from 'react';

import { CopyButton } from '@/components/shared/data/CopyButton';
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

import {
  WEBHOOK_EVENTS,
  useCreateWebhook,
  type WebhookEndpoint,
  type WebhookEventType,
} from '../api';

interface ProjectOption {
  id: string;
  name: string;
}

interface WebhookCreateDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  projects: ProjectOption[];
  defaultProjectId: string;
  onCreated: (webhook: WebhookEndpoint) => void;
}

export function WebhookCreateDialog({
  open,
  onOpenChange,
  projects,
  defaultProjectId,
  onCreated,
}: WebhookCreateDialogProps) {
  const createWebhook = useCreateWebhook();
  const [projectId, setProjectId] = useState(defaultProjectId);
  const [url, setUrl] = useState('');
  const [secret, setSecret] = useState('');
  const [events, setEvents] = useState<WebhookEventType[]>([...WEBHOOK_EVENTS]);
  const [validationError, setValidationError] = useState<string | null>(null);

  const effectiveProjectId =
    projects.find((item) => item.id === projectId)?.id ?? projects[0]?.id ?? '';

  function toggleEvent(eventType: WebhookEventType) {
    setEvents((current) =>
      current.includes(eventType)
        ? current.filter((item) => item !== eventType)
        : [...current, eventType],
    );
  }

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const trimmedUrl = url.trim();
    const trimmedSecret = secret.trim();

    if (!effectiveProjectId) {
      setValidationError('Select a project first.');
      return;
    }
    if (!trimmedUrl.startsWith('https://') && !trimmedUrl.startsWith('http://')) {
      setValidationError('Enter a valid http:// or https:// webhook URL.');
      return;
    }
    if (events.length === 0) {
      setValidationError('Select at least one event type.');
      return;
    }
    if (trimmedSecret && (trimmedSecret.length < 32 || trimmedSecret.length > 100)) {
      setValidationError('Custom signing secret must be 32–100 characters, or leave blank.');
      return;
    }

    setValidationError(null);
    try {
      const created = await createWebhook.mutateAsync({
        projectId: effectiveProjectId,
        url: trimmedUrl,
        eventTypes: events,
        secret: trimmedSecret || undefined,
      });
      setUrl('');
      setSecret('');
      setEvents([...WEBHOOK_EVENTS]);
      onOpenChange(false);
      onCreated(created);
    } catch {
      return;
    }
  }

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>Add webhook</DialogTitle>
          <DialogDescription>
            Receive signed HTTP POST requests when monitored documentation changes or affects a
            dependency.
          </DialogDescription>
        </DialogHeader>

        <form onSubmit={(event) => void submit(event)} className="grid gap-4">
          {projects.length > 1 && (
            <div className="grid gap-1.5">
              <Label htmlFor="webhook-project">Project</Label>
              <select
                id="webhook-project"
                value={effectiveProjectId}
                onChange={(event) => setProjectId(event.target.value)}
                className="h-9 rounded-md border border-input bg-surface-1 px-3 text-sm outline-none focus-visible:border-primary"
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
            <Label htmlFor="webhook-url">Payload URL</Label>
            <Input
              id="webhook-url"
              type="url"
              required
              value={url}
              onChange={(event) => setUrl(event.target.value)}
              placeholder="https://hooks.example.com/sourceripple"
              className="font-mono text-xs"
            />
          </div>

          <fieldset className="grid gap-2">
            <legend className="text-sm font-medium">Subscribed events</legend>
            <div className="grid gap-2 rounded-lg border bg-card p-3">
              {WEBHOOK_EVENTS.map((eventType) => (
                <label key={eventType} className="flex cursor-pointer items-center gap-2.5 text-sm">
                  <input
                    type="checkbox"
                    checked={events.includes(eventType)}
                    onChange={() => toggleEvent(eventType)}
                    className="size-4 accent-[var(--primary)]"
                  />
                  <span className="font-mono text-xs">{eventType}</span>
                </label>
              ))}
            </div>
          </fieldset>

          <div className="grid gap-1.5">
            <Label htmlFor="webhook-secret">Signing secret (optional)</Label>
            <Input
              id="webhook-secret"
              type="text"
              value={secret}
              onChange={(event) => setSecret(event.target.value)}
              placeholder="Leave blank to auto-generate a secret"
              className="font-mono text-xs"
            />
          </div>

          {validationError && <p className="text-xs text-rose">{validationError}</p>}

          <DialogFooter>
            <Button type="button" variant="ghost" onClick={() => onOpenChange(false)}>
              Cancel
            </Button>
            <Button type="submit" disabled={createWebhook.isPending}>
              {createWebhook.isPending ? 'Creating…' : 'Create webhook'}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}

interface WebhookSecretDialogProps {
  webhook: WebhookEndpoint | null;
  onClose: () => void;
}

export function WebhookSecretDialog({ webhook, onClose }: WebhookSecretDialogProps) {
  const [stored, setStored] = useState(false);

  return (
    <Dialog
      open={Boolean(webhook?.secret)}
      onOpenChange={(open) => {
        if (!open && stored) {
          setStored(false);
          onClose();
        }
      }}
    >
      <DialogContent>
        <DialogHeader>
          <DialogTitle>Store your webhook secret</DialogTitle>
          <DialogDescription>
            Verify incoming <code className="font-mono">X-SR-Signature</code> headers using this
            HMAC-SHA256 signing secret.
          </DialogDescription>
        </DialogHeader>

        <div className="flex items-start gap-2.5 rounded-lg border border-amber/35 bg-amber/10 p-3 text-xs text-amber">
          <TriangleAlert aria-hidden="true" className="mt-0.5 size-4 shrink-0" />
          <p>This secret is shown once and cannot be retrieved after you close this dialog.</p>
        </div>

        <div className="flex items-center justify-between gap-2 rounded-lg border bg-card px-3 py-2">
          <code className="overflow-x-auto font-mono text-xs break-all">
            {webhook?.secret ?? ''}
          </code>
          {webhook?.secret && <CopyButton value={webhook.secret} label="Copy signing secret" />}
        </div>

        <label className="flex cursor-pointer items-center gap-2 text-sm">
          <input
            type="checkbox"
            checked={stored}
            onChange={(event) => setStored(event.target.checked)}
            className="size-4 accent-[var(--primary)]"
          />
          <span>I&apos;ve stored this secret</span>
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
