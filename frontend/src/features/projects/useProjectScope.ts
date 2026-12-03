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
  const project = projects.data?.find((item) => item.id === requested) ?? projects.data?.[0];

  return { projects, project, projectId: project?.id ?? '' };
}
