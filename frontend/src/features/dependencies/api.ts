import { queryOptions } from '@tanstack/react-query';

import { api } from '@/lib/api/client';
import type { components } from '@/lib/api/schema';

export type Dependency = components['schemas']['DependencyResponse'];
export type DependencyDraft = components['schemas']['DependencyRequest'];

export const dependenciesKeys = {
  all: ['dependencies'] as const,
  project: (id: string) => ['dependencies', 'project', id] as const,
};

export const dependencyTypes: Record<DependencyDraft['objectType'], string> = {
  SERVICE: 'Service',
  CODE_COMPONENT: 'Code component',
  WORKFLOW: 'Workflow',
  FAQ: 'FAQ',
  KNOWLEDGE_RECORD: 'Knowledge record',
  DATASET: 'Dataset',
  OTHER: 'Other',
};

export const projectDependencies = (projectId: string) =>
  queryOptions({
    queryKey: dependenciesKeys.project(projectId),
    enabled: Boolean(projectId),
    queryFn: async () => {
      const items: Dependency[] = [];
      for (let page = 0, pages = 1; page < pages; page++) {
        const { data } = await api.GET('/api/v1/projects/{projectId}/dependencies', {
          params: { path: { projectId }, query: { page, size: 100 } },
        });
        items.push(...(data?.items ?? []));
        pages = data?.totalPages ?? 0;
      }
      return items;
    },
  });

export async function saveDependency(projectId: string, body: DependencyDraft, id?: string) {
  if (id) {
    await api.PUT('/api/v1/dependencies/{id}', { params: { path: { id } }, body });
  } else {
    await api.POST('/api/v1/projects/{projectId}/dependencies', {
      params: { path: { projectId } },
      body,
    });
  }
}

export async function removeDependency(id: string) {
  await api.DELETE('/api/v1/dependencies/{id}', { params: { path: { id } } });
}
