import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { type FormEvent, useState } from 'react';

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
  dependenciesKeys,
  dependencyTypes,
  type Dependency,
  type DependencyDraft,
  saveDependency,
} from '@/features/dependencies/api';
import { api } from '@/lib/api/client';
import type { components } from '@/lib/api/schema';

interface Props {
  projectId: string;
  watches: components['schemas']['WatchResponse'][];
  entry?: Dependency;
  watch?: string;
  section?: string;
  projects?: { id?: string; name?: string }[];
  onProjectChange?: (id: string) => void;
  close: () => void;
}

export function DependencyEditor({
  projectId,
  watches,
  entry,
  watch,
  section,
  projects,
  onProjectChange,
  close,
}: Props) {
  const client = useQueryClient();
  const [watchId, setWatchId] = useState(entry?.watchId ?? watch ?? '');
  const [sectionKey, setSectionKey] = useState(entry?.sectionKey ?? section ?? '');
  const [validation, setValidation] = useState('');
  const sections = useQuery({
    queryKey: ['watch', watchId, 'sections'],
    enabled: Boolean(watchId),
    queryFn: async () =>
      (
        await api.GET('/api/v1/watches/{watchId}/sections', {
          params: { path: { watchId } },
        })
      ).data ?? [],
  });
  const mutation = useMutation({
    mutationFn: (draft: DependencyDraft) => saveDependency(projectId, draft, entry?.dependencyId),
    onSuccess: async () => {
      await client.invalidateQueries({ queryKey: dependenciesKeys.project(projectId) });
      close();
    },
  });

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const data = new FormData(event.currentTarget);
    const value = (key: string) => String(data.get(key) ?? '').trim();
    if (!value('externalId') || !value('displayName')) {
      setValidation('Enter an external ID and display name.');
      return;
    }
    let metadata: DependencyDraft['metadata'];
    try {
      const parsed: unknown = JSON.parse(value('metadata') || '{}');
      if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
        throw new Error('Expected an object');
      }
      metadata = parsed as DependencyDraft['metadata'];
    } catch {
      setValidation('Enter metadata as a JSON object.');
      return;
    }
    setValidation('');
    mutation.mutate({
      watchId: watchId || undefined,
      sectionKey: sectionKey.trim() || undefined,
      objectType: value('objectType') as DependencyDraft['objectType'],
      externalId: value('externalId'),
      displayName: value('displayName'),
      description: value('description'),
      metadata,
      active: data.has('active'),
    });
  }

  return (
    <Dialog
      open
      onOpenChange={(open) => {
        if (!open && !mutation.isPending) close();
      }}
    >
      <DialogContent className="max-h-[90dvh] overflow-auto">
        <DialogHeader>
          <DialogTitle>{entry ? 'Edit dependency' : 'New dependency'}</DialogTitle>
          <DialogDescription>
            Map a project dependency to a watched source or section.
          </DialogDescription>
        </DialogHeader>
        <form onSubmit={submit} className="space-y-3">
          {projects && onProjectChange && (
            <label className="block space-y-1 text-sm">
              Project
              <select
                className="block w-full rounded-md border border-input bg-card p-2"
                value={projectId}
                onChange={(event) => {
                  onProjectChange(event.target.value);
                  setWatchId('');
                  setSectionKey('');
                }}
              >
                {projects.map((project) => (
                  <option key={project.id} value={project.id}>
                    {project.name}
                  </option>
                ))}
              </select>
            </label>
          )}
          <label className="block space-y-1 text-sm">
            Source
            <select
              required
              disabled={Boolean(entry)}
              className="block w-full rounded-md border border-input bg-card p-2"
              value={watchId}
              onChange={(event) => {
                setWatchId(event.target.value);
                setSectionKey('');
              }}
            >
              <option value="">Select a source</option>
              {watches.map((item) => (
                <option key={item.watchId} value={item.watchId}>
                  {item.name ?? item.canonicalUrl}
                </option>
              ))}
            </select>
          </label>
          <label className="block space-y-1 text-sm">
            Section key
            <Input
              value={sectionKey}
              onChange={(event) => setSectionKey(event.target.value)}
              list="dependency-sections"
              maxLength={500}
              placeholder="All watched sections"
            />
            <datalist id="dependency-sections">
              {sections.data?.map((item) => (
                <option key={item.key} value={item.key}>
                  {item.title}
                </option>
              ))}
            </datalist>
          </label>
          <label className="block space-y-1 text-sm">
            Type
            <select
              name="objectType"
              defaultValue={entry?.objectType ?? 'SERVICE'}
              className="block w-full rounded-md border border-input bg-card p-2"
            >
              {Object.entries(dependencyTypes).map(([key, label]) => (
                <option key={key} value={key}>
                  {label}
                </option>
              ))}
            </select>
          </label>
          <label className="block space-y-1 text-sm">
            External ID
            <Input name="externalId" required maxLength={160} defaultValue={entry?.externalId} />
          </label>
          <label className="block space-y-1 text-sm">
            Display name
            <Input name="displayName" required maxLength={200} defaultValue={entry?.displayName} />
          </label>
          <label className="block space-y-1 text-sm">
            Description
            <Input name="description" maxLength={2000} defaultValue={entry?.description} />
          </label>
          <label className="block space-y-1 text-sm">
            Metadata JSON
            <textarea
              name="metadata"
              rows={3}
              className="block w-full rounded-md border border-input bg-card p-2 font-mono"
              defaultValue={entry?.metadata ? JSON.stringify(entry.metadata, null, 2) : ''}
              placeholder="{}"
            />
          </label>
          {validation && (
            <p className="text-sm text-rose" role="alert">
              {validation}
            </p>
          )}
          <label className="flex items-center gap-2 text-sm">
            <input type="checkbox" name="active" defaultChecked={entry?.active ?? true} />
            Active
          </label>
          {mutation.isError && (
            <p className="text-sm text-rose" role="alert">
              {mutation.error.message}
            </p>
          )}
          <DialogFooter>
            <Button type="button" variant="secondary" disabled={mutation.isPending} onClick={close}>
              Cancel
            </Button>
            <Button type="submit" disabled={mutation.isPending}>
              {entry ? 'Save changes' : 'Create dependency'}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
