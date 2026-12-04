import { useQuery } from '@tanstack/react-query';

export const REPO_URL = 'https://github.com/khalid999devs/SourceRipple';

const API = 'https://api.github.com/repos/khalid999devs/SourceRipple';
const STORAGE_KEY = 'sr_github_repo';
const ONE_HOUR = 60 * 60 * 1000;

export interface GitHubRepo {
  stars: number | null;
}

interface Cached {
  at: number;
  data: GitHubRepo;
}

// One request per visitor per hour: GitHub allows 60 unauthenticated calls an hour per IP.
async function loadRepo(): Promise<GitHubRepo> {
  let stars: number | null = null;
  try {
    const response = await fetch(API, { headers: { Accept: 'application/vnd.github+json' } });
    if (response.status === 200) {
      stars = ((await response.json()) as { stargazers_count?: number }).stargazers_count ?? null;
    }
  } catch {
    stars = null;
  }
  const data: GitHubRepo = { stars };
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
