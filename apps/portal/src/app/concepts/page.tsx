import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { MarkdownRenderer } from "@/components/content/MarkdownRenderer";
import { buildArticleOutline } from "@/content/heading-anchors";
import { listInterviewProblems } from "@/content/interviews";
import { loadFile } from "@/content/loader";
import { renderPortalMarkdown } from "@/content/portal-markdown";
import { pageMetadata } from "@/lib/page-metadata";

export const metadata: Metadata = pageMetadata("/concepts", {
  title: "Concepts Quick Reference",
  description:
    "Quick reference cheatsheet for design patterns, LLD, HLD, complexity, back-of-envelope numbers, and GenAI concepts.",
});

function preserveManualAnchors(
  rawMarkdown: string,
  renderedHtml: string,
  existingIds: ReadonlySet<string>
): string {
  const manualIds = Array.from(
    rawMarkdown.matchAll(/<a\s+id=["']([a-z0-9-]+)["']\s*><\/a>/gi),
    (match) => match[1]
  ).filter((id) => !existingIds.has(id));

  if (manualIds.length === 0) return renderedHtml;

  let output = renderedHtml;
  const remaining: string[] = [];

  for (const id of manualIds) {
    const anchor = `<span id="${id}" class="scroll-mt-20" aria-hidden="true"></span>`;
    if (id === "creational-patterns" && output.includes('id="creational-patterns-5"')) {
      output = output.replace(
        '<h4 id="creational-patterns-5">',
        `${anchor}<h4 id="creational-patterns-5">`
      );
    } else {
      remaining.push(anchor);
    }
  }

  return remaining.length > 0 ? `${remaining.join("")}${output}` : output;
}

export default async function ConceptsPage() {
  const raw = loadFile("CONCEPTS.md", { allowedRoots: ["CONCEPTS.md"] });
  if (!raw) notFound();

  const { html } = await renderPortalMarkdown(raw, "CONCEPTS.md", "/concepts", {
    solutionEntries: listInterviewProblems(),
  });

  const outline = buildArticleOutline([{ html }]);
  const existingIds = new Set(outline.headings.map((heading) => heading.id));
  const finalHtml = preserveManualAnchors(
    raw,
    outline.sections[0]?.html ?? html,
    existingIds
  );

  return (
    <div>
      <div className="mb-5">
        <p className="text-sm font-medium text-blue-700 dark:text-blue-400">
          Resources
        </p>
        <h1 className="mt-1 text-2xl font-bold">Concepts Quick Reference</h1>
      </div>
      <MarkdownRenderer html={finalHtml} />
      <div className="mt-8 border-t border-border pt-4">
        <Link
          href="/resources"
          className="text-sm font-medium text-blue-600 hover:underline dark:text-blue-400"
        >
          ← Back to Resources
        </Link>
      </div>
    </div>
  );
}
