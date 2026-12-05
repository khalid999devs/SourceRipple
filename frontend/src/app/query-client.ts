import { MutationCache, QueryCache, QueryClient } from '@tanstack/react-query';

import { authKeys } from '@/features/auth/api';
import { ApiError } from '@/lib/api/api-error';
import { notifyError } from '@/lib/notify';
import { setSessionHint } from '@/lib/session-hint';

const MAX_RETRIES = 2;

function shouldRetry(failureCount: number, error: Error): boolean {
  if (error instanceof ApiError && !error.retryable && error.status < 500) {
    return false;
  }
  return failureCount < MAX_RETRIES;
}

function handleExpiredSession(client: QueryClient, error: Error): boolean {
  if (!(error instanceof ApiError) || error.status !== 401) return false;
  if (!client.getQueryData(authKeys.me())) return false;

  client.setQueryData(authKeys.me(), null);
  setSessionHint(false);
  return true;
}

export function createQueryClient(): QueryClient {
  const client = new QueryClient({
    queryCache: new QueryCache({
      onError: (error, query) => {
        if (handleExpiredSession(client, error)) return;
        if (query.state.data !== undefined) {
          notifyError(error);
        }
      },
    }),
    // Every failed mutation is reported here once. A page that already shows the error sets
    // meta.errorShownInline, and a form that shows field errors next to its inputs sets
    // meta.fieldErrorsInline, so the same message is not repeated in a toast.
    mutationCache: new MutationCache({
      onError: (error, _variables, _context, mutation) => {
        if (handleExpiredSession(client, error)) return;
        if (mutation.meta?.errorShownInline === true) return;
        const inlineFields = mutation.meta?.fieldErrorsInline === true;
        if (inlineFields && error instanceof ApiError && error.fieldErrors.length > 0) return;
        notifyError(error);
      },
    }),
    defaultOptions: {
      queries: {
        staleTime: 30_000,
        retry: shouldRetry,
        refetchOnWindowFocus: false,
      },
      mutations: {
        retry: false,
      },
    },
  });

  return client;
}
