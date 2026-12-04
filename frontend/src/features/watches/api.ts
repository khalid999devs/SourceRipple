import { queryOptions } from '@tanstack/react-query';

import { api } from '@/lib/api/client';

export const watchesKeys = {
  all: ['watches'] as const,
};

export const watchVersions = (watchId: string) =>
  queryOptions({
    queryKey: ['watch', watchId, 'versions'],
    enabled: Boolean(watchId),
    queryFn: async () =>
      (
        await api.GET('/api/v1/watches/{watchId}/versions', {
          params: { path: { watchId }, query: { page: 0, size: 10 } },
        })
      ).data?.items ?? [],
  });
