import { buildRegistry, getDraftHrefs } from "@/content/registry";
import { loadFile } from "@/content/loader";
import { demoteHeadings } from "@/content/heading-anchors";
import { renderPortalMarkdown } from "@/content/portal-markdown";
import { MarkdownRenderer } from "@/components/content/MarkdownRenderer";
import { ContentList } from "@/components/content/ContentList";
import { ContentSection } from "@/components/content/ContentSection";
import { firstLesson } from "@/lib/hub-nav";
import Link from "next/link";
import { PageHeader } from "@/components/content/PageHeader";
import { hubMetadata } from "@/lib/page-metadata";

export const metadata = hubMetadata("/coding");

export default async function CodingPage() {
  const { codingTopics } = buildRegistry();
  const draftHrefs = getDraftHrefs();
  const codingListItems = codingTopics.map((topic) => {
    const isDraft = draftHrefs.has(topic.href);
    return {
      ...topic,
      difficulty: isDraft ? undefined : topic.difficulty,
      status: isDraft ? "Coming soon" : undefined,
    };
  });

  const first = firstLesson(codingTopics);

  const overviewRaw = loadFile("05-coding-problems/README.md");
  const overviewHtml = overviewRaw
    ? demoteHeadings(
        (await renderPortalMarkdown(
          overviewRaw,
          "05-coding-problems/README.md",
          "/coding"
        )).html
      )
    : "";

  return (
    <div data-pagefind-body="">
      <PageHeader
        title="🔁 Coding Patterns"
        description="Algorithm pattern packs used in coding rounds that often accompany system design interviews."
      />

      {first ? (
        <p className="mt-4">
          <Link href={first.href} className="font-medium text-accent hover:underline">
            Start with the first lesson: {first.title}
          </Link>
        </p>
      ) : null}

      {overviewHtml && (
        <ContentSection>
          <MarkdownRenderer html={overviewHtml} />
        </ContentSection>
      )}

      <ContentSection title="Available Pattern Packs" className="mt-8">
        <ContentList items={codingListItems} />
      </ContentSection>
    </div>
  );
}
