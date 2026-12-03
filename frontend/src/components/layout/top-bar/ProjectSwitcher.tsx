import { useQuery } from '@tanstack/react-query';
import { Check, ChevronsUpDown, FolderKanban } from 'lucide-react';
import { Link } from 'react-router';

import { Button } from '@/components/ui/form/button';
import { Popover, PopoverContent, PopoverTrigger } from '@/components/ui/overlay/popover';
import { useMe } from '@/features/auth/api';
import { organizationProjects } from '@/features/projects/api';
import { usePreferencesStore } from '@/stores/preferences-store';

export function ProjectSwitcher() {
  const { data: me } = useMe();
  const organization = usePreferencesStore((state) => state.activeOrganizationId);
  const active = usePreferencesStore((state) => state.activeProjectId);
  const select = usePreferencesStore((state) => state.setActiveProject);
  const organizationId =
    me?.organizations?.find((item) => item.id === organization)?.id ??
    me?.organizations?.[0]?.id ??
    '';
  const { data: projects } = useQuery(organizationProjects(organizationId));
  const visible = projects?.filter((project) => !project.archivedAt && project.id) ?? [];
  const selected = visible.find((project) => project.id === active);

  return (
    <Popover>
      <PopoverTrigger asChild>
        <Button variant="outline" size="sm" className="hidden text-muted-foreground sm:inline-flex">
          <FolderKanban aria-hidden />
          {selected?.name ?? 'All projects'}
          <ChevronsUpDown aria-hidden />
        </Button>
      </PopoverTrigger>
      <PopoverContent align="start" className="flex w-64 flex-col gap-3 text-sm">
        <div className="grid gap-1">
          <Button
            aria-pressed={!selected}
            className="justify-between"
            type="button"
            variant="ghost"
            size="sm"
            onClick={() => select(null)}
          >
            All projects{!selected && <Check aria-hidden />}
          </Button>
          {visible.map((project) => (
            <Button
              key={project.id}
              aria-pressed={project.id === selected?.id}
              className="justify-between"
              type="button"
              variant="ghost"
              size="sm"
              onClick={() => select(project.id ?? null)}
            >
              {project.name}
              {project.id === selected?.id && <Check aria-hidden />}
            </Button>
          ))}
        </div>
        <Button asChild variant="secondary" size="sm">
          <Link to="/app/projects">Go to projects</Link>
        </Button>
      </PopoverContent>
    </Popover>
  );
}
