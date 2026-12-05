import { useMemo } from 'react';
import { Link } from 'react-router';

import { useActiveSection } from '@/marketing/hooks/useActiveSection';

export interface LegalSection {
  id: string;
  label: string;
}

const LEGAL_PAGES = [
  { label: 'Privacy', path: '/privacy' },
  { label: 'Terms', path: '/terms' },
  { label: 'Contact', path: '/contact' },
] as const;

interface LegalTocProps {
  path: string;
  sections: readonly LegalSection[];
}

export function LegalToc({ path, sections }: LegalTocProps) {
  const ids = useMemo(() => sections.map((section) => section.id), [sections]);
  const active = useActiveSection(ids);

  return (
    <nav className="toc" aria-label="On this page">
      <span className="toc-label">On this page</span>
      {sections.map((section) => {
        const current = section.id === active;
        return (
          <Link
            key={section.id}
            to={{ pathname: path, hash: `#${section.id}` }}
            className={current ? 'is-active' : undefined}
            aria-current={current ? 'true' : undefined}
          >
            {section.label}
          </Link>
        );
      })}
      <div className="toc-switch">
        {LEGAL_PAGES.map((page) => (
          <Link
            key={page.path}
            to={page.path}
            className={page.path === path ? 'is-on' : undefined}
            aria-current={page.path === path ? 'page' : undefined}
          >
            {page.label}
          </Link>
        ))}
      </div>
    </nav>
  );
}
