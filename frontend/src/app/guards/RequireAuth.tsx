import { Navigate, Outlet, useLocation } from 'react-router';

import { RouteFallback } from '@/components/shared/RouteFallback';
import { useMe } from '@/features/auth/api';
import { hasRole } from '@/lib/roles';

const ONBOARDING_PATH = '/app/onboarding';
const ADMIN_PATH = '/app/admin';

export function RequireAuth() {
  const { pathname, search } = useLocation();
  const { data: me, isPending, isError, error } = useMe();

  if (isPending) {
    return <RouteFallback />;
  }
  if (isError && !me) {
    throw error;
  }
  if (!me) {
    const next = encodeURIComponent(pathname + search);
    return <Navigate to={`/login?next=${next}`} replace />;
  }
  if (!me.organizations?.length) {
    // An admin manages users without being in any organization, so the admin page stays open.
    const admin = hasRole(me.roles, 'ADMIN');
    const allowed = pathname === ONBOARDING_PATH || (admin && pathname.startsWith(ADMIN_PATH));
    if (!allowed) return <Navigate to={admin ? ADMIN_PATH : ONBOARDING_PATH} replace />;
  }

  return <Outlet />;
}
