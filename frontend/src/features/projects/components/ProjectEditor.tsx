import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';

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
import { projectsKeys } from '@/features/projects/api';
import { api } from '@/lib/api/client';
import type { components } from '@/lib/api/schema';
import { usePreferencesStore } from '@/stores/preferences-store';

type Project = components['schemas']['ProjectResponse'];
type EditorMode = 'create' | 'edit' | 'archive';

export function ProjectEditor({
  mode,
  organizationId,
  project,
  onClose,
}: {
  mode: EditorMode;
  organizationId: string;
  project?: Project;
  onClose: () => void;
}) {
  const [name, setName] = useState(project?.name ?? '');
  const [description, setDescription] = useState(project?.description ?? '');
  const client = useQueryClient();
  const activeProjectId = usePreferencesStore((state) => state.activeProjectId);
  const setActiveProject = usePreferencesStore((state) => state.setActiveProject);
  const archive = mode === 'archive';
  const label = archive ? 'Archive project' : mode === 'edit' ? 'Edit project' : 'New project';
  const save = useMutation({
    async mutationFn() {
      const body = { name: name.trim(), description: description.trim() || undefined };
      if (mode === 'create') {
        await api.POST('/api/v1/organizations/{organizationId}/projects', {
          params: { path: { organizationId } },
          body,
        });
      } else if (project?.id) {
        const params = { path: { projectId: project.id } };
        if (archive) await api.DELETE('/api/v1/projects/{projectId}', { params });
        else await api.PATCH('/api/v1/projects/{projectId}', { params, body });
      }
    },
    async onSuccess() {
      if (archive && project?.id && project.id === activeProjectId) {
        setActiveProject(null);
      }
      await client.invalidateQueries({ queryKey: projectsKeys.all });
      onClose();
    },
  });

  return (
    <Dialog
      open
      onOpenChange={(open) => {
        if (!open && !save.isPending) onClose();
      }}
    >
      <DialogContent>
        <form
          className="grid gap-4"
          onSubmit={(event) => {
            event.preventDefault();
            save.mutate();
          }}
        >
          <DialogHeader>
            <DialogTitle>{label}</DialogTitle>
            <DialogDescription>
              {archive
                ? `Archiving ${project?.name ?? 'this project'} pauses its watches.`
                : 'A project groups the pages one codebase or team depends on.'}
            </DialogDescription>
          </DialogHeader>
          {!archive && (
            <>
              <label className="grid gap-2 text-sm">
                Project name
                <Input
                  required
                  maxLength={100}
                  value={name}
                  onChange={(event) => setName(event.target.value)}
                />
              </label>
              <label className="grid gap-2 text-sm">
                Description (optional)
                <textarea
                  className="min-h-20 rounded-md border border-input bg-background p-2"
                  maxLength={1000}
                  value={description}
                  onChange={(event) => setDescription(event.target.value)}
                />
              </label>
            </>
          )}
          <DialogFooter>
            <Button type="button" variant="ghost" onClick={onClose} disabled={save.isPending}>
              Cancel
            </Button>
            <Button
              type="submit"
              variant={archive ? 'destructive' : 'default'}
              disabled={save.isPending || (!archive && !name.trim())}
            >
              {archive ? 'Archive' : mode === 'edit' ? 'Save changes' : 'Create project'}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
