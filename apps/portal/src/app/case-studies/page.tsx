import { buildRegistry } from "@/content/registry";
import { ContentList } from "@/components/content/ContentList";
import { ContentSection } from "@/components/content/ContentSection";
import { PageHeader } from "@/components/content/PageHeader";
import { hubMetadata } from "@/lib/page-metadata";

export const metadata = hubMetadata("/case-studies");

export default function CaseStudiesPage() {
  const { caseStudies } = buildRegistry();

  return (
    <div data-pagefind-body="">
      <PageHeader
        title="📊 Case Studies"
        description="Real company architecture deep-dives"
      />

      <ContentSection>
        <ContentList items={caseStudies} />
      </ContentSection>
    </div>
  );
}
