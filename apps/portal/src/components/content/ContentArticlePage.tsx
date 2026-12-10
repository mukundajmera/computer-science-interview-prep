import type { Difficulty } from "@/content/types";
import type { MarkdownSection } from "@/content/markdown-sections";
import {
  buildArticleOutline,
  MIN_TOC_HEADINGS,
  selectTocHeadings,
} from "@/content/heading-anchors";
import { DifficultyBadge } from "@/components/content/DifficultyBadge";
import { MarkdownRenderer } from "@/components/content/MarkdownRenderer";
import { PrevNext } from "@/components/content/PrevNext";
import { DiagramList } from "@/components/content/DiagramList";
import type { Diagram } from "@/content/diagrams";
import { CodeTabs } from "@/components/content/CodeTabs";
import type { CodeLanguage } from "@/content/code-files";
import { Toc } from "@/components/content/Toc";
import { MarkCompleteButton } from "@/components/progress/MarkCompleteButton";

interface ContentArticlePageProps {
  title: string;
  subtitle?: string;
  difficulty: Difficulty;
  contentId?: string;
  sections: MarkdownSection[];
  emptyText?: string;
  moreSections?: MarkdownSection[];
  moreTitle?: string;
  /** Java and Python source for the page; shown in a "Code" section with tabs. */
  codeFiles?: CodeLanguage[];
  /** Mermaid diagrams for the page; shown in a "Diagrams" section before the code. */
  diagrams?: Diagram[];
}

/**
 * Article body only. Head tags come from each route's `generateMetadata`
 * (see `src/lib/article-metadata.ts`) — tags rendered here would be hoisted
 * next to the root layout defaults instead of replacing them.
 */
function MarkdownSectionList({ sections }: { sections: MarkdownSection[] }) {
  return (
    <div className="space-y-8">
      {sections.map((section, index) => (
        <section key={section.label ?? index}>
          {section.label ? (
            <h2 className="mb-3 text-lg font-semibold text-gray-700 dark:text-gray-200">
              {section.label}
            </h2>
          ) : null}
          <MarkdownRenderer html={section.html} />
        </section>
      ))}
    </div>
  );
}

export function ContentArticlePage({
  title,
  subtitle,
  difficulty,
  contentId,
  sections,
  emptyText = "No documentation available yet.",
  moreSections = [],
  moreTitle = "More",
  codeFiles = [],
  diagrams = [],
}: ContentArticlePageProps) {
  // One page-scoped pass: heading ids stay unique across every Markdown file the
  // article renders, and the contents list is built from the same ids.
  const outline = buildArticleOutline(sections, moreSections);
  const tocHeadings = selectTocHeadings(outline.headings);
  const hasToc = tocHeadings.length >= MIN_TOC_HEADINGS;

  return (
    <div>
      <div className="flex items-center gap-3">
        <h1 className="text-2xl font-bold">{title}</h1>
        <DifficultyBadge difficulty={difficulty} />
      </div>
      {subtitle ? (
        <p className="mt-1 text-sm text-gray-500 dark:text-gray-400">{subtitle}</p>
      ) : null}

      {contentId ? (
        <div className="mt-4">
          <MarkCompleteButton contentId={contentId} />
        </div>
      ) : null}

      <div className="mt-6 lg:flex lg:items-start lg:gap-6 xl:gap-10">
        <div className="min-w-0 flex-1">
          {outline.sections.length > 0 ? (
            <MarkdownSectionList sections={outline.sections} />
          ) : (
            <p className="text-gray-500 dark:text-gray-400">{emptyText}</p>
          )}

          {outline.moreSections.length > 0 ? (
            <div className="mt-10 border-t pt-8">
              <h2 className="mb-6 text-xl font-bold text-gray-800 dark:text-gray-100">{moreTitle}</h2>
              <MarkdownSectionList sections={outline.moreSections} />
            </div>
          ) : null}

          {diagrams.length > 0 ? (
            <div className="mt-10 border-t pt-8" id="page-diagrams">
              <h2 className="mb-6 text-xl font-bold text-gray-800 dark:text-gray-100">Diagrams</h2>
              <DiagramList diagrams={diagrams} />
            </div>
          ) : null}

          {codeFiles.length > 0 ? (
            <div className="mt-10 border-t pt-8" id="code">
              <h2 className="mb-6 text-xl font-bold text-gray-800 dark:text-gray-100">Code</h2>
              <CodeTabs languages={codeFiles} idPrefix="code" />
            </div>
          ) : null}

          <PrevNext contentId={contentId} />
        </div>

        {hasToc ? <Toc items={tocHeadings} /> : null}
      </div>
    </div>
  );
}
