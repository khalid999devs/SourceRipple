import { describe, expect, it, vi } from 'vitest';

import { ApiError } from '@/lib/api/api-error';

import { applyFieldErrors } from './form-errors';

interface WatchForm {
  url: string;
  name: string;
}

function validationError(fieldErrors: { field: string; message: string }[]) {
  return new ApiError(400, {
    error: 'VALIDATION_FAILED',
    message: 'Check the highlighted fields.',
    retryable: false,
    fieldErrors,
  });
}

describe('applyFieldErrors', () => {
  it('puts each server message on the field it names', () => {
    const setError = vi.fn();

    applyFieldErrors<WatchForm>(
      validationError([
        { field: 'url', message: 'Use an https address.' },
        { field: 'name', message: 'Too long.' },
      ]),
      setError,
      ['url', 'name'],
    );

    expect(setError).toHaveBeenCalledWith('url', {
      type: 'server',
      message: 'Use an https address.',
    });
    expect(setError).toHaveBeenCalledWith('name', { type: 'server', message: 'Too long.' });
  });

  it('skips fields the form does not have', () => {
    const setError = vi.fn();

    applyFieldErrors<WatchForm>(
      validationError([{ field: 'intervalHours', message: 'Too short.' }]),
      setError,
      ['url', 'name'],
    );

    expect(setError).not.toHaveBeenCalled();
  });

  it('ignores errors that did not come from the API', () => {
    const setError = vi.fn();

    applyFieldErrors<WatchForm>(new Error('Network down'), setError, ['url']);

    expect(setError).not.toHaveBeenCalled();
  });
});
