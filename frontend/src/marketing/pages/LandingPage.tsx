import { useDocumentTitle } from '@/hooks/useDocumentTitle';
import { HeroSection } from '../components/hero/HeroSection';
import { CompareSection } from '../components/sections/CompareSection';
import { HowItWorksSection } from '../components/sections/HowItWorksSection';
import { BentoSection } from '../components/sections/BentoSection';
import { DevelopersSection } from '../components/sections/DevelopersSection';
import { OpenSourceSection } from '../components/sections/OpenSourceSection';
import { FaqSection } from '../components/FaqAccordion';
import { CloserSection } from '../components/sections/CloserSection';

export function LandingPage() {
  useDocumentTitle('Know which projects a web change touches');

  return (
    <>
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
