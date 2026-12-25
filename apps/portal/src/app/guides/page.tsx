import type { Metadata } from "next";
import { ContentList } from "@/components/content/ContentList";
import { ContentSection } from "@/components/content/ContentSection";
import { PageHeader } from "@/components/content/PageHeader";
import { PORTAL_GUIDES } from "@/content/route-manifest";
import { pageMetadata } from "@/lib/page-metadata";

export const metadata: Metadata = pageMetadata("/guides", {
  title: "Guides",
  description:
    "Frameworks, templates, and reference guides for LLD, HLD, and GenAI system design interviews.",
});

export default function GuidesPage() {
  const items = PORTAL_GUIDES.map((guide) => ({
    id: `guide-${guide.slug}`,
    href: guide.href,
    title: guide.title,
    description: guide.description,
    meta: guide.section,
  }));

  return (
    <div data-pagefind-body="">
      <PageHeader
        title="📖 Guides"
        description="Frameworks, templates, and reference guides for LLD, HLD, and GenAI system design interviews."
      />

      <ContentSection>
        <ContentList items={items} />
      </ContentSection>
    </div>
  );
}
