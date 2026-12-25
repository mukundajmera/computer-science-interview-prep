import { buildRegistry } from "@/content/registry";
import { listGuidesForSection } from "@/content/route-manifest";
import { ContentList } from "@/components/content/ContentList";
import { ContentSection } from "@/components/content/ContentSection";
import { firstLesson } from "@/lib/hub-nav";
import Link from "next/link";
import { PageHeader } from "@/components/content/PageHeader";
import { hubMetadata } from "@/lib/page-metadata";

export const metadata = hubMetadata("/genai");

export default function GenAIPage() {
  const { genaiConcepts, genaiLLD, genaiHLD } = buildRegistry();
  const guides = listGuidesForSection("/genai").map((guide) => ({
    id: `guide-${guide.slug}`,
    href: guide.href,
    title: guide.title,
    description: guide.description,
  }));

  const first = firstLesson(genaiConcepts);

  return (
    <div data-pagefind-body="">
      <PageHeader
        title="🤖 GenAI Systems"
        description="Generative AI / LLM system design"
      />

      <ContentSection title="Guides">
        <ContentList items={guides} />
      </ContentSection>

      {first ? (
        <p className="mt-4">
          <Link href={first.href} className="font-medium text-accent hover:underline">
            Recommended first lesson: {first.title}
          </Link>
        </p>
      ) : null}

      <ContentSection title="Concepts">
        <ContentList items={genaiConcepts} />
      </ContentSection>

      <ContentSection title="LLD Components">
        <ContentList items={genaiLLD} />
      </ContentSection>

      <ContentSection title="HLD Systems">
        <ContentList items={genaiHLD} />
      </ContentSection>
    </div>
  );
}
