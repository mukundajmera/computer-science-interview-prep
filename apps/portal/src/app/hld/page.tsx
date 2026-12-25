import { buildRegistry } from "@/content/registry";
import { listGuidesForSection } from "@/content/route-manifest";
import { ContentList } from "@/components/content/ContentList";
import { ContentSection } from "@/components/content/ContentSection";
import { PageHeader } from "@/components/content/PageHeader";
import { hubMetadata } from "@/lib/page-metadata";

export const metadata = hubMetadata("/hld");

export default function HLDProjectsPage() {
  const { hldProjects } = buildRegistry();
  const guides = listGuidesForSection("/hld").map((guide) => ({
    id: `guide-${guide.slug}`,
    href: guide.href,
    title: guide.title,
    description: guide.description,
  }));
  const completeProjects = hldProjects.filter((p) => p.status === "complete");
  const comingSoonProjects = hldProjects.filter((p) => p.status !== "complete");

  return (
    <div data-pagefind-body="">
      <PageHeader
        title="🌐 HLD Projects"
        description={`${completeProjects.length} complete system designs`}
      />

      <ContentSection title="Guides">
        <ContentList items={guides} />
      </ContentSection>

      <ContentSection>
        <ContentList items={completeProjects} />
      </ContentSection>

      {comingSoonProjects.length > 0 ? (
        <ContentSection title="Coming Soon" className="mt-8">
          <ContentList
            items={comingSoonProjects.map((project) => ({
              ...project,
              difficulty: undefined,
              disabled: true,
              status: "Coming Soon",
            }))}
          />
        </ContentSection>
      ) : null}
    </div>
  );
}
