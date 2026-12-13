import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router';
import { beforeEach, describe, expect, it, vi } from 'vitest';

import { api } from '@/lib/api/client';

import type { Impact } from '../api';
import { ImpactReviewSheet } from './ImpactReviewSheet';

vi.mock('@/lib/api/client', () => ({ api: { GET: vi.fn(), PATCH: vi.fn() } }));

const IMPACT: Impact = {
  impactId: 'impact-1',
  changeId: 'change-1',
  projectId: 'project-1',
  projectName: 'Payments',
  canonicalUrl: 'https://docs.vendor.example/payments',
  sectionKey: 'payments/parameters',
  externalId: 'billing-api',
  displayName: 'Billing API',
  confidence: 'MATCHED',
  reviewStatus: 'NEW',
  createdAt: '2026-12-13T09:00:00Z',
  evidence: { key: 'payments/parameters', oldText: 'customer_id', newText: 'customer_ref' },
};

function renderSheet(canReview = true) {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter>
        <ImpactReviewSheet id="impact-1" canReview={canReview} close={() => {}} />
      </MemoryRouter>
    </QueryClientProvider>,
  );
}

describe('ImpactReviewSheet', () => {
  beforeEach(() => {
    vi.mocked(api.GET).mockResolvedValue({ data: IMPACT } as never);
    vi.mocked(api.PATCH).mockImplementation(async (_path, init) => {
      const body = (init as { body: { status: Impact['reviewStatus']; note?: string } }).body;
      return { data: { ...IMPACT, reviewStatus: body.status, reviewerNote: body.note } } as never;
    });
  });

  it('asks for a note before an impact can be dismissed', async () => {
    const user = userEvent.setup();
    renderSheet();

    await user.click(await screen.findByRole('button', { name: 'Dismiss' }));

    expect(screen.getByRole('alert')).toHaveTextContent('Add a note to dismiss this impact.');
    expect(api.PATCH).not.toHaveBeenCalled();
  });

  it('dismisses with the note once one is written', async () => {
    const user = userEvent.setup();
    renderSheet();

    await user.type(
      await screen.findByPlaceholderText('Add context for your team'),
      '  Not used by us  ',
    );
    await user.click(screen.getByRole('button', { name: 'Dismiss' }));

    await waitFor(() =>
      expect(api.PATCH).toHaveBeenCalledWith('/api/v1/impacts/{id}', {
        params: { path: { id: 'impact-1' } },
        body: { status: 'DISMISSED', note: 'Not used by us' },
      }),
    );
  });

  it('shows the evidence but no review buttons to a member who cannot review', async () => {
    renderSheet(false);

    expect(await screen.findByText('customer_ref')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Dismiss' })).not.toBeInTheDocument();
    expect(screen.queryByPlaceholderText('Add context for your team')).not.toBeInTheDocument();
  });
});
