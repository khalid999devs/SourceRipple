import { useState } from 'react';
import { Link, Outlet } from 'react-router';
import { Menu, X } from 'lucide-react';

import { BrandIcon } from '@/components/shared/BrandIcon';
import { GitHubIcon, GitHubStarsBadge } from '@/marketing/components/GitHubStars';

import '@/styles/marketing/base.css';
import '@/styles/marketing/landing.css';
import '@/styles/marketing/features.css';

export function MarketingShell() {
  const [menuOpen, setMenuOpen] = useState(false);

  return (
    <div className={`m-body flex min-h-screen flex-col ${menuOpen ? 'is-menu-open' : ''}`}>
      <header className="m-nav">
        <div className="m-wrap">
          <Link to="/" className="m-logo">
            <BrandIcon size={22} className="brand" />
            SourceRipple
          </Link>

          <nav className="m-links" aria-label="Main">
            <a href="/#product">Product</a>
            <a href="/#how">How it works</a>
            <a href="/#developers">Developers</a>
            <a
              href="https://github.com/khalid999devs/SourceRipple#readme"
              target="_blank"
              rel="noreferrer"
            >
              Docs
            </a>
          </nav>

          <div className="m-actions">
            <a
              href="https://github.com/khalid999devs/SourceRipple"
              target="_blank"
              rel="noreferrer"
              className="gh-pill"
              aria-label="SourceRipple on GitHub"
            >
              <GitHubIcon className="lucide" />
              GitHub
              <GitHubStarsBadge />
            </a>

            <Link to="/login" className="btn btn-ghost">
              Log in
            </Link>

            <Link to="/register" className="btn btn-primary btn-pill">
              Get started
            </Link>

            <button
              type="button"
              className="btn btn-secondary m-menu"
              aria-label={menuOpen ? 'Close menu' : 'Open menu'}
              aria-expanded={menuOpen}
              aria-controls="m-sheet"
              onClick={() => setMenuOpen(!menuOpen)}
            >
              {menuOpen ? (
                <X className="lucide" aria-hidden="true" />
              ) : (
                <Menu className="lucide" aria-hidden="true" />
              )}
            </button>
          </div>
        </div>

        <nav className="m-sheet" id="m-sheet" aria-label="Mobile">
          <a href="/#product" onClick={() => setMenuOpen(false)}>
            Product
          </a>
          <a href="/#how" onClick={() => setMenuOpen(false)}>
            How it works
          </a>
          <a href="/#developers" onClick={() => setMenuOpen(false)}>
            Developers
          </a>
          <a
            href="https://github.com/khalid999devs/SourceRipple#readme"
            target="_blank"
            rel="noreferrer"
            onClick={() => setMenuOpen(false)}
          >
            Docs
          </a>
          <a
            href="https://github.com/khalid999devs/SourceRipple"
            target="_blank"
            rel="noreferrer"
            className="m-sheet-gh"
            onClick={() => setMenuOpen(false)}
          >
            <GitHubIcon className="lucide" />
            GitHub
            <GitHubStarsBadge />
          </a>
          <div className="m-sheet-ctas">
            <Link
              to="/login"
              className="btn btn-secondary"
              onClick={() => setMenuOpen(false)}
            >
              Log in
            </Link>
            <Link
              to="/register"
              className="btn btn-primary"
              onClick={() => setMenuOpen(false)}
            >
              Get started
            </Link>
          </div>
        </nav>
      </header>

      <main className="flex-1">
        <Outlet />
      </main>

      <footer className="m-footer">
        <div className="m-wrap">
          <div className="m-footer-grid">
            <div className="m-footer-brand">
              <Link to="/" className="m-logo">
                <BrandIcon size={22} className="brand" />
                SourceRipple
              </Link>
              <p>
                Change intelligence for the web dependencies of software teams.
              </p>
            </div>
            <div>
              <h2>PRODUCT</h2>
              <ul>
                <li>
                  <a href="/#how">How it works</a>
                </li>
                <li>
                  <Link to="/login">Live demo</Link>
                </li>
                <li>
                  <a href="/#product">Status</a>
                </li>
              </ul>
            </div>
            <div>
              <h2>DEVELOPERS</h2>
              <ul>
                <li>
                  <a
                    href="https://github.com/khalid999devs/SourceRipple#readme"
                    target="_blank"
                    rel="noreferrer"
                  >
                    Docs
                  </a>
                </li>
                <li>
                  <a href="/#developers">REST API</a>
                </li>
                <li>
                  <a href="/#developers">Webhooks</a>
                </li>
                <li>
                  <a href="/#developers">MCP</a>
                </li>
              </ul>
            </div>
            <div>
              <h2>COMPANY</h2>
              <ul>
                <li>
                  <a
                    href="https://github.com/khalid999devs/SourceRipple"
                    target="_blank"
                    rel="noreferrer"
                  >
                    GitHub
                  </a>
                </li>
                <li>
                  <a
                    href="https://github.com/khalid999devs/SourceRipple/blob/develop/CONTRIBUTING.md"
                    target="_blank"
                    rel="noreferrer"
                  >
                    Contributing
                  </a>
                </li>
                <li>
                  <a
                    href="https://github.com/khalid999devs/SourceRipple/blob/develop/SECURITY.md"
                    target="_blank"
                    rel="noreferrer"
                  >
                    Security
                  </a>
                </li>
              </ul>
            </div>
            <div>
              <h2>LEGAL</h2>
              <ul>
                <li>
                  <Link to="/privacy">Privacy</Link>
                </li>
                <li>
                  <Link to="/terms">Terms</Link>
                </li>
              </ul>
            </div>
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
