import { useMutation, useQueryClient } from '@tanstack/react-query';
import { RefreshCw } from 'lucide-react';
import { useEffect, useRef } from 'react';
import { useNavigate } from 'react-router';

import { Button } from '@/components/ui/form/button';
import { authKeys } from '@/features/auth/api';
import { api } from '@/lib/api/client';
import { usePreferencesStore } from '@/stores/preferences-store';

interface AutoWorkspaceProps {
  displayName?: string;
}

/** Creates the maintainer's one workspace, so nobody has to name an organization first. */
export function AutoWorkspace({ displayName }: AutoWorkspaceProps) {
  const client = useQueryClient();
  const navigate = useNavigate();
  const setOrganization = usePreferencesStore((state) => state.setActiveOrganization);
  const started = useRef(false);

  const create = useMutation({
    async mutationFn() {
      const name = `${displayName?.trim() || 'My'} workspace`.slice(0, 100);
      const { data } = await api.POST('/api/v1/organizations', { body: { name } });
      if (!data?.id) throw new Error('The organization response did not include an ID.');
      setOrganization(data.id);
      await client.invalidateQueries({ queryKey: authKeys.me() });
      await navigate('/app', { replace: true });
    },
  });

  useEffect(() => {
    // Strict mode mounts twice in development; one workspace is enough.
    if (started.current) return;
    started.current = true;
    create.mutate();
  }, [create]);

  return (
    <main className="grid min-h-dvh place-items-center px-4">
      {create.isError ? (
        <div className="grid max-w-sm justify-items-center gap-3 text-center">
          <p className="text-sm">Your workspace could not be set up.</p>
          <p className="text-[13px] text-muted-foreground">
            {create.error instanceof Error ? create.error.message : 'Try again in a moment.'}
          </p>
          <Button size="sm" variant="secondary" onClick={() => create.mutate()}>
            <RefreshCw aria-hidden />
            Try again
          </Button>
        </div>
      ) : (
        <p role="status" className="text-sm text-muted-foreground">
          Setting up your workspace…
        </p>
      )}
    </main>
  );
}
