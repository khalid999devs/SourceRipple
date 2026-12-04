import type { ReactNode } from 'react';
import { Link, Navigate, useSearchParams } from 'react-router';

import { features } from '@/app/features';
import { BrandIcon } from '@/components/shared/BrandIcon';
import { ThemeMenu } from '@/components/shared/ThemeMenu';
import { useMe } from '@/features/auth/api';
import { safeNextPath } from '@/features/auth/next-path';

interface AuthLayoutProps {
  title: string;
  description: string;
  footer: ReactNode;
  children: ReactNode;
  wide?: boolean;
}

export function AuthLayout({ title, description, footer, children, wide }: AuthLayoutProps) {
  const [searchParams] = useSearchParams();
  const { data: me } = useMe();

  if (me) {
    return <Navigate to={safeNextPath(searchParams.get('next'))} replace />;
  }

  return (
    <div className="relative flex flex-1 flex-col overflow-hidden">
      <div
        aria-hidden
        className="pointer-events-none absolute -top-40 -left-32 h-[900px] w-[1300px] max-w-[115vw] [mask-image:radial-gradient(110%_95%_at_0_0,#000,transparent_70%)] blur-[28px] [background:conic-gradient(from_100deg_at_0_0,transparent_0deg,rgb(255_255_255/4%)_5deg,transparent_12deg,rgb(255_255_255/2.5%)_20deg,transparent_28deg)]"
      />

      <header className="relative flex h-[72px] items-center justify-between px-6 sm:px-10">
        <Link to="/" className="flex items-center gap-2 text-[15px] font-medium tracking-tight">
          <BrandIcon size={20} />
          SourceRipple
        </Link>
        <div className="flex items-center gap-3">
          <ThemeMenu />
          <Link
            to="/"
            className="text-[13px] text-muted-foreground transition-colors duration-150 hover:text-foreground"
          >
            Back to site
          </Link>
        </div>
      </header>

      <main className="relative flex flex-1 flex-col items-center justify-center px-6 pt-6 pb-16">
        <div className={`flex w-full flex-col gap-8 ${wide ? 'max-w-[440px]' : 'max-w-[360px]'}`}>
          <header className="flex flex-col items-center gap-3 text-center">
            <BrandIcon size={36} />
            <h1 className="mt-3 text-2xl font-medium tracking-[-0.02em]">{title}</h1>
            <p className="text-[14px] text-muted-foreground">{description}</p>
          </header>
          {children}
          <p className="text-center text-[13px] text-muted-foreground">{footer}</p>
        </div>
      </main>

      <footer className="relative pb-8 text-center text-xs text-subtle">
        Open source · Apache-2.0
        {features.legalPages && (
          <>
            {' · '}
            <Link to="/privacy" className="hover:text-foreground">
              Privacy
            </Link>
            {' · '}
            <Link to="/terms" className="hover:text-foreground">
              Terms
            </Link>
          </>
        )}
      </footer>
    </div>
  );
}
