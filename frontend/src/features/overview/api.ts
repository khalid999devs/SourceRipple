import { api } from '@/lib/api/client';
import type { components } from '@/lib/api/schema';

const WEEK = 7 * 24 * 60 * 60 * 1_000;

export type Change = components['schemas']['Summary'] & { projectId: string };

export const overviewKeys = {
  all: ['overview'] as const,
  changes: (ids: string[]) => ['overview', 'changes', ids] as const,
};

export function changeUrl(change: Change) {
  return `/app/changes/${change.changeId}?project=${change.projectId}`;
}

/** Splits a canonical URL into its host and path for two-tone rows. */
export function splitUrl(url = '') {
  const bare = url.replace(/^https?:\/\//, '').replace(/\/$/, '');
  const slash = bare.indexOf('/');
  return slash < 0
    ? { host: bare, path: '/' }
    : { host: bare.slice(0, slash), path: bare.slice(slash) };
}

const newestFirst = (left: Change, right: Change) =>
  Date.parse(right.occurredAt ?? '') - Date.parse(left.occurredAt ?? '');

async function projectChanges(projectId: string, cutoff: number): Promise<Change[]> {
  const items: Change[] = [];

  for (let page = 0, totalPages = 1; page < totalPages; page += 1) {
    const { data } = await api.GET('/api/v1/projects/{projectId}/changes', {
      params: { path: { projectId }, query: { page, size: 100 } },
    });
    const batch = data?.items ?? [];
    items.push(...batch.map((change) => ({ ...change, projectId })));
    totalPages = data?.totalPages ?? 0;

    if (!batch.length || Date.parse(batch.at(-1)?.occurredAt ?? '') < cutoff) break;
  }

  return items.filter((change) => change.changeId).sort(newestFirst);
}

export async function getRecentChanges(ids: string[]) {
  const cutoff = Date.now() - WEEK;
  const lists = await Promise.all(ids.map((id) => projectChanges(id, cutoff)));

  const latestByProject = new Map(
    lists.flatMap((list) => (list[0] ? [[list[0].projectId, list[0]] as const] : [])),
  );

  const changes = Array.from(
    new Map(lists.flat().map((change) => [change.changeId, change])).values(),
  ).sort(newestFirst);

  return {
    latestByProject,
    recent: changes.slice(0, 5),
    count: changes.filter((change) => Date.parse(change.occurredAt ?? '') >= cutoff).length,
  };
}
