import { queryOptions } from '@tanstack/react-query';

import { api } from '@/lib/api/client';
import type { components } from '@/lib/api/schema';

export type Impact = components['schemas']['ImpactResponse'];

export const impactsKeys = {
  all: ['impacts'] as const,
  project: (id: string) => ['impacts', 'project', id] as const,
  detail: (id: string) => ['impacts', 'detail', id] as const,
};

export const projectImpacts = (projectId: string, status?: Impact['reviewStatus']) =>
  queryOptions({
    queryKey: [...impactsKeys.project(projectId), status],
    enabled: Boolean(projectId),
    queryFn: async () => {
      const items: Impact[] = [];
      for (let page = 0, pages = 1; page < pages; page++) {
        const { data } = await api.GET('/api/v1/projects/{projectId}/impacts', {
          params: { path: { projectId }, query: { status, page, size: 100 } },
        });
        items.push(...(data?.items ?? []));
        pages = data?.totalPages ?? 0;
      }
      return items;
    },
  });

export const isOpenImpact = (impact: Impact) =>
  impact.reviewStatus === 'NEW' || impact.reviewStatus === 'INVESTIGATING';
