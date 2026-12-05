import { Menu, X } from 'lucide-react';
import { useState } from 'react';
import { Link, useLocation } from 'react-router';

import { BrandIcon } from '@/components/shared/BrandIcon';
import { ThemePicker } from '@/components/shared/ThemePicker';
import { Button } from '@/components/ui/form/button';
import {
  Sheet,
  SheetClose,
  SheetContent,
  SheetTitle,
  SheetTrigger,
} from '@/components/ui/overlay/sheet';
import { GitHubIcon, GitHubStarsBadge } from '@/marketing/components/GitHubStars';
import { REPO_URL } from '@/marketing/hooks/useGitHubRepo';

import { SECTION_LINKS } from './marketing-links';

const MENU_BUTTON = 'hidden size-[44px] p-0 max-[720px]:inline-flex [&_svg]:size-[16px]';

export function MarketingMenu({ stars, signedIn }: { stars: number | null; signedIn: boolean }) {
  const location = useLocation();
  const [menu, setMenu] = useState({ open: false, key: location.key });
  if (menu.key !== location.key) {
    setMenu({ open: false, key: location.key });
  }

  return (
    <Sheet open={menu.open} onOpenChange={(open) => setMenu((current) => ({ ...current, open }))}>
      <SheetTrigger asChild>
        <Button variant="secondary" size="md" className={MENU_BUTTON} aria-label="Open menu">
          <Menu aria-hidden="true" />
        </Button>
      </SheetTrigger>
      <SheetContent
        side="top"
        showClose={false}
        aria-describedby={undefined}
        className="m-sheet gap-0 bg-background shadow-none"
      >
        <SheetTitle className="sr-only">Menu</SheetTitle>
        <div className="m-sheet-bar">
          <Link to="/" className="m-logo">
            <BrandIcon className="brand" />
            SourceRipple
          </Link>
          <SheetClose asChild>
            <Button variant="secondary" size="md" className={MENU_BUTTON} aria-label="Close menu">
              <X aria-hidden="true" />
            </Button>
          </SheetClose>
        </div>
        <nav className="m-sheet-links" aria-label="Mobile">
          {SECTION_LINKS.map((link) => (
            <Link key={link.hash} to={{ pathname: '/', hash: link.hash }}>
              {link.label}
            </Link>
          ))}
          <a href={`${REPO_URL}#readme`} target="_blank" rel="noreferrer">
            Docs
          </a>
          <Link to="/contact">Contact</Link>
          <a href={REPO_URL} target="_blank" rel="noreferrer">
            <GitHubIcon />
            GitHub
            <GitHubStarsBadge stars={stars} />
          </a>
          <div className="py-5">
            <ThemePicker />
          </div>
          <div className="m-sheet-ctas">
            {signedIn ? (
              <Button asChild className="h-[48px] text-[15px]">
                <Link to="/app">Open dashboard</Link>
              </Button>
            ) : (
              <>
                <Button asChild variant="secondary" className="h-[48px] text-[15px]">
                  <Link to="/login">Log in</Link>
                </Button>
                <Button asChild className="h-[48px] text-[15px]">
                  <Link to="/register">Get started</Link>
                </Button>
              </>
            )}
          </div>
        </nav>
      </SheetContent>
    </Sheet>
  );
}
