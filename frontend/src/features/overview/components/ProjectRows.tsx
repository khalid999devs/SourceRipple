import { Link } from 'react-router';

import { RelativeTime } from '@/components/shared/data/RelativeTime';
import type { components } from '@/lib/api/schema';

import { StatusRing } from './StatusRing';

type Summary = components['schemas']['ProjectSummaryResponse'];

export interface ProjectRow {
  id: string;
  name: string;
  summary?: Summary | null;
}

const TILE_COLOURS = ['bg-primary', 'bg-emerald', 'bg-orange', 'bg-sky', 'bg-amber', 'bg-rose'];
const GRID =
  'grid grid-cols-[minmax(0,1fr)_72px_72px_72px] items-center gap-3 sm:grid-cols-[minmax(0,1fr)_96px_110px_90px_96px]';

export function ProjectTile({ name, index }: { name: string; index: number }) {
  return (
    <span
      aria-hidden="true"
      className={`grid size-4 shrink-0 place-items-center rounded-[4px] text-[9px] font-semibold text-background ${TILE_COLOURS[index % TILE_COLOURS.length]}`}
    >
      {name.charAt(0).toUpperCase()}
    </span>
  );
}

export function ProjectRows({ rows }: { rows: ProjectRow[] }) {
  return (
    <div role="table" aria-label="Projects" className="text-[13px]">
      <div role="row" className={`${GRID} h-8 border-b border-hairline px-1 text-xs text-subtle`}>
        <span role="columnheader">Name</span>
        <span role="columnheader">New</span>
        <span role="columnheader">Investigating</span>
        <span role="columnheader">Sources</span>
        <span role="columnheader" className="hidden text-right sm:block">
          Last check
        </span>
      </div>
      {rows.map((row, index) => {
        const fresh = row.summary?.impactsByStatus?.NEW ?? 0;
        const investigating = row.summary?.impactsByStatus?.INVESTIGATING ?? 0;
        const failing = row.summary?.failingSources ?? 0;

        return (
          <Link
            key={row.id}
            role="row"
            to={
              fresh || investigating ? `/app/impacts?project=${row.id}` : `/app/projects/${row.id}`
            }
            className={`${GRID} h-12 border-b border-hairline px-1 transition-colors duration-150 hover:bg-surface-2`}
          >
            <span role="cell" className="flex min-w-0 items-center gap-2.5 font-medium">
              <ProjectTile name={row.name} index={index} />
              <span className="truncate">{row.name}</span>
            </span>
            <span role="cell" className="flex items-center gap-1.5 text-muted-foreground">
              <StatusRing tone={fresh ? 'new' : 'idle'} />
              {fresh}
            </span>
            <span role="cell" className="flex items-center gap-1.5 text-muted-foreground">
              <StatusRing tone={investigating ? 'investigating' : 'idle'} />
              {investigating}
            </span>
            <span role="cell" className="text-muted-foreground">
              {row.summary?.watchCount ?? 0}
              {failing > 0 && <span className="ml-1.5 text-rose">· {failing} failing</span>}
            </span>
            <span role="cell" className="hidden text-right text-xs text-subtle sm:block">
              {row.summary?.lastCheckAt ? <RelativeTime at={row.summary.lastCheckAt} /> : 'Not yet'}
            </span>
          </Link>
        );
      })}
    </div>
  );
}
