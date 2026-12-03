import { queryOptions } from '@tanstack/react-query';

import { api } from '@/lib/api/client';

export const projectsKeys = {
  all: ['projects'] as const,
  organization: (id: string) => ['projects', 'organization', id] as const,
  detail: (id: string) => ['projects', 'detail', id] as const,
  summary: (id: string) => ['projects', 'summary', id] as const,
  watches: (id: string) => ['projects', 'watches', id] as const,
};

export const organizationProjects = (organizationId: string) =>
  queryOptions({
    queryKey: projectsKeys.organization(organizationId),
    enabled: Boolean(organizationId),
    queryFn: async () => {
      const result = [];
      for (let page = 0, totalPages = 1; page < totalPages; page += 1) {
        const { data } = await api.GET('/api/v1/organizations/{organizationId}/projects', {
          params: { path: { organizationId }, query: { page, size: 100 } },
        });
        result.push(...(data?.items ?? []));
        totalPages = data?.totalPages ?? 0;
      }
      return result;
    },
  });

export const projectDetail = (projectId: string) =>
  queryOptions({
    queryKey: projectsKeys.detail(projectId),
    enabled: Boolean(projectId),
    queryFn: async () =>
      (await api.GET('/api/v1/projects/{projectId}', { params: { path: { projectId } } })).data ??
      null,
  });

export const projectSummary = (projectId: string) =>
  queryOptions({
    queryKey: projectsKeys.summary(projectId),
    enabled: Boolean(projectId),
    queryFn: async () =>
      (await api.GET('/api/v1/projects/{projectId}/summary', { params: { path: { projectId } } }))
        .data ?? null,
  });

export const projectWatches = (projectId: string) =>
  queryOptions({
    queryKey: projectsKeys.watches(projectId),
    enabled: Boolean(projectId),
    queryFn: async () =>
      (
        await api.GET('/api/v1/projects/{projectId}/watches', {
          params: { path: { projectId }, query: { page: 0, size: 100 } },
        })
      ).data?.items ?? [],
  });
