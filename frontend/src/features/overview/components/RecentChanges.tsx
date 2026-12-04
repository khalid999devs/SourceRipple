import { Link } from 'react-router';

import { RelativeTime } from '@/components/shared/data/RelativeTime';

import { changeUrl, splitUrl, type Change } from '../api';
import { StatusRing } from './StatusRing';

export function RecentChanges({ changes }: { changes: Change[] }) {
  return (
    <ul className="border-t border-hairline text-[13px]">
      {changes.map((item) => {
        const { host, path } = splitUrl(item.canonicalUrl);
        const sections = item.sectionsChanged ?? 0;

        return (
          <li key={item.changeId}>
            <Link
              to={changeUrl(item)}
              className="flex h-11 items-center gap-3 border-b border-hairline px-1 transition-colors duration-150 hover:bg-surface-2"
            >
              <StatusRing tone="new" />
              <span className="shrink-0 font-medium">{path}</span>
              <span className="min-w-0 truncate text-muted-foreground">{host}</span>
              <span className="ml-auto hidden shrink-0 items-center rounded-full border px-2 py-0.5 text-xs text-muted-foreground sm:inline-flex">
                {sections} {sections === 1 ? 'section' : 'sections'}
              </span>
              <span className="w-14 shrink-0 text-right text-xs text-subtle">
                <RelativeTime at={item.occurredAt} />
              </span>
            </Link>
          </li>
        );
      })}
    </ul>
  );
}
