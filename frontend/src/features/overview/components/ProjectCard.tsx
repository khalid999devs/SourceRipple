import { Link } from 'react-router';

import { RelativeTime } from '@/components/shared/data/RelativeTime';
import { StatusBadge } from '@/components/shared/data/StatusBadge';
import { Badge } from '@/components/ui/display/badge';
import { Button } from '@/components/ui/form/button';
import type { components } from '@/lib/api/schema';
import { cn } from '@/lib/utils';

import { changeUrl, type Change } from '../api';

type Summary = components['schemas']['ProjectSummaryResponse'];

interface ProjectCardProps {
  id: string;
  name: string;
  summary?: Summary | null;
  latest?: Change;
}

function shortUrl(url = '') {
  return url.replace(/^https?:\/\//, '').replace(/\/$/, '');
}

export function ProjectCard({ id, name, summary, latest }: ProjectCardProps) {
  const fresh = summary?.impactsByStatus?.NEW ?? 0;
  const investigating = summary?.impactsByStatus?.INVESTIGATING ?? 0;
  const open = fresh + investigating;
  const sources = summary?.watchCount ?? 0;

  return (
    <article
      className={cn(
        'flex min-h-52 flex-col gap-4 rounded-xl bg-card p-5',
        fresh ? 'glow-blue' : investigating ? 'glow-violet' : '',
      )}
    >
      <header className="flex items-start justify-between gap-3">
        <div className="min-w-0">
          <h2 className="truncate text-base font-semibold">
            <Link to={`/app/projects/${id}`} className="transition-colors hover:text-brand">
              {name}
            </Link>
          </h2>
          <p className="text-xs text-muted-foreground">
            {sources} {sources === 1 ? 'source' : 'sources'}
          </p>
        </div>
        {fresh ? (
          <StatusBadge status="NEW" count={fresh} />
        ) : investigating ? (
          <StatusBadge status="INVESTIGATING" count={investigating} />
        ) : (
          <Badge variant="zinc">All clear</Badge>
        )}
      </header>

      <div className="flex-1" />

      <div className="rounded-lg bg-background/60 p-3">
        <p className="text-xs text-muted-foreground">Latest change</p>
        {latest ? (
          <Link
            to={changeUrl(latest)}
            className="mt-0.5 block truncate text-sm font-medium transition-colors hover:text-brand"
          >
            {shortUrl(latest.canonicalUrl)}
          </Link>
        ) : (
          <p className="mt-0.5 text-sm text-muted-foreground">Nothing in the last 7 days</p>
        )}
      </div>

      <footer className="flex items-center justify-between gap-3">
        <span className="text-xs text-muted-foreground">
          {summary?.lastCheckAt ? (
            <>
              Checked <RelativeTime at={summary.lastCheckAt} />
            </>
          ) : (
            'Not checked yet'
          )}
        </span>
        <Button
          asChild
          size="sm"
          variant={open ? 'default' : 'secondary'}
          className={cn(
            fresh && 'bg-ripple-gradient text-white hover:brightness-110',
            !fresh && investigating && 'bg-violet text-[#120a33] hover:bg-violet/85',
          )}
        >
          <Link to={open ? `/app/impacts?project=${id}` : `/app/projects/${id}`}>
            {open ? 'Review' : 'Open'}
          </Link>
        </Button>
      </footer>
    </article>
  );
}
