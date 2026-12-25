import { buildRegistry } from "@/content/registry";
import { listGuidesForSection } from "@/content/route-manifest";
import { ContentList } from "@/components/content/ContentList";
import { ContentSection } from "@/components/content/ContentSection";
import { PageHeader } from "@/components/content/PageHeader";
import { hubMetadata } from "@/lib/page-metadata";

export const metadata = hubMetadata("/lld");

export default function LLDPage() {
  const { lldProjects } = buildRegistry();
  const guides = listGuidesForSection("/lld").map((guide) => ({
    id: `guide-${guide.slug}`,
    href: guide.href,
    title: guide.title,
    description: guide.description,
  }));

  const groups: Record<string, typeof lldProjects> = {
    Beginner: lldProjects.filter((p) => p.difficulty === "beginner"),
    Intermediate: lldProjects.filter((p) => p.difficulty === "intermediate"),
    Advanced: lldProjects.filter((p) => p.difficulty === "advanced"),
  };

  return (
    <div data-pagefind-body="">
      <PageHeader
        title="🏗️ LLD Projects"
        description={`${lldProjects.length} low-level design projects with Java & Python`}
      />

      <ContentSection title="Guides">
        <ContentList items={guides} />
      </ContentSection>

      {Object.entries(groups).map(([level, items]) => (
        <ContentSection key={level} title={level}>
          <ContentList items={items} />
        </ContentSection>
      ))}
    </div>
  );
}
