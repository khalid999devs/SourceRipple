import { useQuery } from '@tanstack/react-query';
import { useSearchParams } from 'react-router';

import { useMe } from '@/features/auth/api';
import { usePreferencesStore } from '@/stores/preferences-store';

import { organizationProjects } from './api';

export function useProjectScope() {
  const [params] = useSearchParams();
  const activeOrganizationId = usePreferencesStore((state) => state.activeOrganizationId);
  const activeProjectId = usePreferencesStore((state) => state.activeProjectId);
  const { data: me } = useMe();
  const organizationId =
    me?.organizations?.find((item) => item.id === activeOrganizationId)?.id ??
    me?.organizations?.[0]?.id ??
    '';
  const projects = useQuery(organizationProjects(organizationId));
  const requested = params.get('project') ?? activeProjectId;
  const activeProjects = projects.data?.filter((item) => item.id && !item.archivedAt) ?? [];
  const project = activeProjects.find((item) => item.id === requested);

  return { projects, activeProjects, projectId: project?.id ?? '' };
}
