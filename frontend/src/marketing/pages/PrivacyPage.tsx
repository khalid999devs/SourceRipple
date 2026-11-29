import { PageMeta } from '@/marketing/components/PageMeta';

export function PrivacyPage() {
  return (
    <section className="mx-auto flex max-w-3xl flex-col gap-4 px-6 py-24">
      <PageMeta
        title="Privacy · SourceRipple"
        description="What SourceRipple stores, and what it never collects."
        path="/privacy"
      />
      <h1 className="text-3xl font-semibold tracking-tight">Privacy</h1>
      <p className="text-muted-foreground">
        Draft, to be reviewed before any commercial launch. SourceRipple sets no tracking cookies
        and sends no analytics to third parties.
      </p>
    </section>
  );
}
