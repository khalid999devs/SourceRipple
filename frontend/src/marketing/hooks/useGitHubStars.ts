import { useEffect, useState } from 'react';

const STORAGE_KEY = 'sr_gh_stars';
const STORAGE_TIME_KEY = 'sr_gh_stars_ts';
const ONE_HOUR_MS = 60 * 60 * 1000;
const REPO_URL = 'https://api.github.com/repos/khalid999devs/SourceRipple';

export function useGitHubStars(): number | null {
  const [stars, setStars] = useState<number | null>(() => {
    try {
      const cached = sessionStorage.getItem(STORAGE_KEY);
      const cachedTs = sessionStorage.getItem(STORAGE_TIME_KEY);
      if (cached && cachedTs) {
        const age = Date.now() - Number(cachedTs);
        if (age < ONE_HOUR_MS) {
          return Number(cached);
        }
      }
    } catch {
      // Ignore storage errors in sandboxed contexts
    }
    return 54;
  });

  useEffect(() => {
    let active = true;

    async function loadStars() {
      try {
        const cached = sessionStorage.getItem(STORAGE_KEY);
        const cachedTs = sessionStorage.getItem(STORAGE_TIME_KEY);
        if (cached && cachedTs && Date.now() - Number(cachedTs) < ONE_HOUR_MS) {
          return;
        }

        const res = await fetch(REPO_URL);
        if (!res.ok) return;

        const data = (await res.json()) as { stargazers_count?: number };
        if (typeof data.stargazers_count === 'number' && active) {
          setStars(data.stargazers_count);
          sessionStorage.setItem(STORAGE_KEY, String(data.stargazers_count));
          sessionStorage.setItem(STORAGE_TIME_KEY, String(Date.now()));
        }
      } catch {
        // Fallback remains if network or CSP fails
      }
    }

    void loadStars();

    return () => {
      active = false;
    };
  }, []);

  return stars;
}
