import { FaqSection } from '@/marketing/components/FaqAccordion';
import { HeroSection } from '@/marketing/components/hero/HeroSection';
import { PageMeta } from '@/marketing/components/PageMeta';
import { BentoSection } from '@/marketing/components/sections/BentoSection';
import { CloserSection } from '@/marketing/components/sections/CloserSection';
import { CompareSection } from '@/marketing/components/sections/CompareSection';
import { DevelopersSection } from '@/marketing/components/sections/DevelopersSection';
import { HowItWorksSection } from '@/marketing/components/sections/HowItWorksSection';
import { OpenSourceSection } from '@/marketing/components/sections/OpenSourceSection';

export function LandingPage() {
  return (
    <>
      <PageMeta
        title="SourceRipple · Know which projects a web change touches"
        description="Open-source, agent-ready change intelligence. SourceRipple watches the pages your products depend on, shows exactly what changed and flags the projects that depend on it."
        path="/"
      />
      <HeroSection />
      <CompareSection />
      <HowItWorksSection />
      <BentoSection />
      <DevelopersSection />
      <OpenSourceSection />
      <FaqSection />
      <CloserSection />
    </>
  );
}
