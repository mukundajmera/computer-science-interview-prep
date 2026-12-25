import { buildRegistry } from "@/content/registry";
import { listGuidesForSection } from "@/content/route-manifest";
import { ContentList } from "@/components/content/ContentList";
import { ContentSection } from "@/components/content/ContentSection";
import { PageHeader } from "@/components/content/PageHeader";
import { hubMetadata } from "@/lib/page-metadata";

export const metadata = hubMetadata("/hld-concepts");

export default function HLDConceptsPage() {
  const { hldConcepts } = buildRegistry();
  const guides = listGuidesForSection("/hld-concepts").map((guide) => ({
    id: `guide-${guide.slug}`,
    href: guide.href,
    title: guide.title,
    description: guide.description,
  }));

  return (
    <div data-pagefind-body="">
      <PageHeader
        title="⚙️ HLD Concepts"
        description={`${hldConcepts.length} system design building blocks`}
      />

      <ContentSection title="Guides">
        <ContentList items={guides} />
      </ContentSection>

      <ContentSection>
        <ContentList items={hldConcepts} />
      </ContentSection>
    </div>
  );
}
