import { useQuery } from '@tanstack/react-query';

export const REPO_URL = 'https://github.com/khalid999devs/SourceRipple';

const API = 'https://api.github.com/repos/khalid999devs/SourceRipple';
const STORAGE_KEY = 'sr_github_repo';
const ONE_HOUR = 60 * 60 * 1000;
const ACTIVITY_WEEKS = 36;

export interface LanguageShare {
  name: string;
  percent: number;
}

export interface GitHubRepo {
  stars: number | null;
  forks: number | null;
  languages: LanguageShare[] | null;
  contributors: number | null;
  weeks: number[][] | null;
}

interface Cached {
  at: number;
  data: GitHubRepo;
}

async function getJson<T>(path: string): Promise<T | null> {
  const response = await fetch(`${API}${path}`, {
    headers: { Accept: 'application/vnd.github+json' },
  });
  if (response.status !== 200) {
    return null;
  }
  return (await response.json()) as T;
}

function toShares(bytes: Record<string, number>): LanguageShare[] | null {
  const entries = Object.entries(bytes).sort((a, b) => b[1] - a[1]);
  const total = entries.reduce((sum, [, value]) => sum + value, 0);
  if (total === 0) {
    return null;
  }
  const top = entries.slice(0, 2).map(([name, value]) => ({
    name,
    percent: Math.round((value / total) * 100),
  }));
  const rest = 100 - top.reduce((sum, share) => sum + share.percent, 0);
  return rest > 0 ? [...top, { name: 'Other', percent: rest }] : top;
}

function settled<T>(result: PromiseSettledResult<T | null>): T | null {
  return result.status === 'fulfilled' ? result.value : null;
}

async function loadRepo(): Promise<GitHubRepo> {
  const [repo, languages, contributors, activity] = await Promise.allSettled([
    getJson<{ stargazers_count: number; forks_count: number }>(''),
    getJson<Record<string, number>>('/languages'),
    getJson<unknown[]>('/contributors?per_page=100'),
    getJson<{ days: number[] }[]>('/stats/commit_activity'),
  ]);
  const repoData = settled(repo);
  const languageData = settled(languages);
  const contributorData = settled(contributors);
  const activityData = settled(activity);
  const data: GitHubRepo = {
    stars: repoData?.stargazers_count ?? null,
    forks: repoData?.forks_count ?? null,
    languages: languageData ? toShares(languageData) : null,
    contributors: Array.isArray(contributorData) ? contributorData.length : null,
    weeks: Array.isArray(activityData)
      ? activityData.slice(-ACTIVITY_WEEKS).map((week) => week.days)
      : null,
  };
  try {
    sessionStorage.setItem(STORAGE_KEY, JSON.stringify({ at: Date.now(), data }));
  } catch {
    return data;
  }
  return data;
}

function readCache(): Cached | undefined {
  try {
    const raw = sessionStorage.getItem(STORAGE_KEY);
    if (!raw) {
      return undefined;
    }
    const cached = JSON.parse(raw) as Cached;
    return Date.now() - cached.at < ONE_HOUR ? cached : undefined;
  } catch {
    return undefined;
  }
}

export function useGitHubRepo(): GitHubRepo | undefined {
  const { data } = useQuery({
    queryKey: ['github-repo'],
    queryFn: loadRepo,
    staleTime: ONE_HOUR,
    retry: false,
    initialData: () => readCache()?.data,
    initialDataUpdatedAt: () => readCache()?.at,
  });
  return data;
}
