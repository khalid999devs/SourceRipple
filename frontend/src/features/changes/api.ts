import { queryOptions } from '@tanstack/react-query';

import { api } from '@/lib/api/client';

export const changesKeys = {
  all: ['changes'] as const,
  project: (id: string) => ['changes', 'project', id] as const,
  detail: (id: string) => ['changes', 'detail', id] as const,
};

export const projectChanges = (projectId: string) =>
  queryOptions({
    queryKey: changesKeys.project(projectId),
    enabled: Boolean(projectId),
    queryFn: async () => {
      const items = [];
      for (let page = 0, pages = 1; page < pages; page++) {
        const { data } = await api.GET('/api/v1/projects/{projectId}/changes', {
          params: { path: { projectId }, query: { page, size: 100 } },
        });
        items.push(...(data?.items ?? []));
        pages = data?.totalPages ?? 0;
      }
      return items;
    },
  });

export const changeDetail = (id: string) =>
  queryOptions({
    queryKey: changesKeys.detail(id),
    enabled: Boolean(id),
    queryFn: async () =>
      (await api.GET('/api/v1/changes/{id}', { params: { path: { id } } })).data ?? null,
  });
