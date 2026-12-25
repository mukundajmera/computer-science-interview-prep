import Link from "next/link";
import { listProblemBankTopics } from "@/content/registry";
import { loadFile } from "@/content/loader";
import { demoteHeadings } from "@/content/heading-anchors";
import { renderPortalMarkdown } from "@/content/portal-markdown";
import { MarkdownRenderer } from "@/components/content/MarkdownRenderer";
import { ContentList } from "@/components/content/ContentList";
import { ContentSection } from "@/components/content/ContentSection";
import { PageHeader } from "@/components/content/PageHeader";
import { pageMetadata } from "@/lib/page-metadata";

export const metadata = pageMetadata("/coding/practice", {
  title: "Coding Problem Bank",
  description:
    "Canonical coding practice problems organized by topic, with Java and Python solutions.",
});

export default async function CodingPracticeIndexPage() {
  const topics = listProblemBankTopics();
  const totalProblems = topics.reduce((sum, topic) => sum + topic.count, 0);

  const readmeRaw = loadFile("05-coding-problems/problem-bank/README.md");
  const readmeHtml = readmeRaw
    ? demoteHeadings(
        (
          await renderPortalMarkdown(
            readmeRaw,
            "05-coding-problems/problem-bank/README.md",
            "/coding/practice"
          )
        ).html
      )
    : "";

  return (
    <div data-pagefind-body="">
      <div className="mb-4">
        <Link
          href="/coding"
          className="text-sm text-muted hover:text-foreground"
        >
          ← Coding Patterns
        </Link>
      </div>

      <PageHeader
        title="Coding Problem Bank"
        description={`${totalProblems} canonical pages across ${topics.length} topics, with Java and Python solutions.`}
      />

      {readmeHtml ? (
        <ContentSection>
          <MarkdownRenderer html={readmeHtml} />
        </ContentSection>
      ) : null}

      <ContentSection title="Topics" className="mt-8">
        <ContentList
          items={topics.map((topic) => ({
            id: `problem-bank-topic-${topic.slug}`,
            href: topic.href,
            title: topic.title,
            meta: `${topic.count} ${topic.count === 1 ? "problem" : "problems"}`,
          }))}
          emptyText="No practice topics available yet."
        />
      </ContentSection>
    </div>
  );
}
