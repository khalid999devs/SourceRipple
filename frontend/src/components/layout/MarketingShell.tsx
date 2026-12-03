import { useEffect } from 'react';
import { Link, Outlet, useLocation } from 'react-router';

import { BrandIcon } from '@/components/shared/BrandIcon';
import { Button } from '@/components/ui/form/button';
import { useMe } from '@/features/auth/api';
import { GitHubIcon, GitHubStarsBadge } from '@/marketing/components/GitHubStars';
import { REPO_URL, useGitHubRepo } from '@/marketing/hooks/useGitHubRepo';

import { MarketingMenu } from './MarketingMenu';
import { SECTION_LINKS } from './marketing-links';

import '@/styles/marketing/base.css';
import '@/styles/marketing/landing.css';
import '@/styles/marketing/features.css';

const FOOTER_COLUMNS = [
  {
    title: 'PRODUCT',
    links: [{ label: 'How it works', to: { pathname: '/', hash: '#how' } }],
  },
  {
    title: 'DEVELOPERS',
    links: [
      { label: 'Docs', href: `${REPO_URL}#readme` },
      { label: 'REST API', to: { pathname: '/', hash: '#developers' } },
      { label: 'Webhooks', to: { pathname: '/', hash: '#developers' } },
      { label: 'MCP', to: { pathname: '/', hash: '#developers' } },
    ],
  },
  {
    title: 'COMPANY',
    links: [
      { label: 'GitHub', href: REPO_URL },
      { label: 'Contributing', href: `${REPO_URL}/blob/develop/CONTRIBUTING.md` },
      { label: 'Security', href: `${REPO_URL}/blob/develop/SECURITY.md` },
    ],
  },
  {
    title: 'LEGAL',
    links: [
      { label: 'Privacy', to: { pathname: '/privacy' } },
      { label: 'Terms', to: { pathname: '/terms' } },
    ],
  },
];

function useHashScroll() {
  const { hash, key } = useLocation();
  useEffect(() => {
    if (hash) {
      document.getElementById(hash.slice(1))?.scrollIntoView();
    }
  }, [hash, key]);
}

export function MarketingShell() {
  const stars = useGitHubRepo()?.stars ?? null;
  const { data: me } = useMe();
  useHashScroll();

  return (
    <div className="m-body flex min-h-screen flex-col">
      <header className="m-nav">
        <div className="m-wrap">
          <Link to="/" className="m-logo">
            <BrandIcon className="brand" />
            SourceRipple
          </Link>

          <nav className="m-links" aria-label="Main">
            {SECTION_LINKS.map((link) => (
              <Link key={link.hash} to={{ pathname: '/', hash: link.hash }}>
                {link.label}
              </Link>
            ))}
            <a href={`${REPO_URL}#readme`} target="_blank" rel="noreferrer">
              Docs
            </a>
          </nav>

          <div className="m-actions">
            <a
              href={REPO_URL}
              target="_blank"
              rel="noreferrer"
              className="gh-pill"
              aria-label={
                stars === null ? 'SourceRipple on GitHub' : `SourceRipple on GitHub, ${stars} stars`
              }
            >
              <GitHubIcon />
              GitHub
              <GitHubStarsBadge stars={stars} />
            </a>
            {me ? (
              <Button asChild variant="ghost" size="md" className="max-[720px]:hidden">
                <Link to="/app">Open dashboard</Link>
              </Button>
            ) : (
              <Button asChild variant="ghost" size="md" className="max-[720px]:hidden">
                <Link to="/login">Log in</Link>
              </Button>
            )}
            <Button
              asChild
              variant="gradient"
              size="md"
              shape="pill"
              className="max-[720px]:h-[44px]"
            >
              <Link to="/register">Get started</Link>
            </Button>
            <MarketingMenu stars={stars} me={me ?? null} />
          </div>
        </div>
      </header>

      <main className="flex-1">
        <Outlet />
      </main>

      <footer className="m-footer">
        <div className="m-wrap">
          <div className="m-footer-grid">
            <div className="m-footer-brand">
              <Link to="/" className="m-logo">
                <BrandIcon className="brand" />
                SourceRipple
              </Link>
              <p>Change intelligence for the web dependencies of software teams.</p>
            </div>
            {FOOTER_COLUMNS.map((column) => (
              <div key={column.title}>
                <h2>{column.title}</h2>
                <ul>
                  {column.links.map((link) => (
                    <li key={link.label}>
                      {'href' in link ? (
                        <a href={link.href} target="_blank" rel="noreferrer">
                          {link.label}
                        </a>
                      ) : (
                        <Link to={link.to}>{link.label}</Link>
                      )}
                    </li>
                  ))}
                </ul>
              </div>
            ))}
          </div>
          <div className="m-footer-base">
            <span>© 2026 SourceRipple · Apache-2.0</span>
            <span>Public preview</span>
          </div>
        </div>
      </footer>
    </div>
  );
}
