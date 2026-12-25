import { buildRegistry } from "@/content/registry";
import { ContentList } from "@/components/content/ContentList";
import { ContentSection } from "@/components/content/ContentSection";
import { PageHeader } from "@/components/content/PageHeader";
import { hubMetadata } from "@/lib/page-metadata";

export const metadata = hubMetadata("/hld-concepts");

export default function HLDConceptsPage() {
  const { hldConcepts } = buildRegistry();

  return (
    <div data-pagefind-body="">
      <PageHeader
        title="⚙️ HLD Concepts"
        description={`${hldConcepts.length} system design building blocks`}
      />

      <ContentSection>
        <ContentList items={hldConcepts} />
      </ContentSection>
    </div>
  );
}
