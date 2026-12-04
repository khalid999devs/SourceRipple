import { useMatches } from 'react-router';

export interface CrumbHandle {
  crumb: string;
}

export interface Crumb {
  path: string;
  label: string;
}

function isCrumbHandle(handle: unknown): handle is CrumbHandle {
  return (
    typeof handle === 'object' &&
    handle !== null &&
    'crumb' in handle &&
    typeof handle.crumb === 'string'
  );
}

export function useRouteCrumbs(): Crumb[] {
  return useMatches().flatMap((match) =>
    isCrumbHandle(match.handle) ? [{ path: match.pathname, label: match.handle.crumb }] : [],
  );
}
