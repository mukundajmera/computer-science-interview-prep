import type { Difficulty } from "@/content/types";
import type { MarkdownSection } from "@/content/markdown-sections";
import {
  ANCHOR_CLASS,
  buildArticleOutline,
  buildTocGroups,
  MIN_TOC_HEADINGS,
  type ArticleSection,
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
import { buildRegistry, getDraftHrefs } from "@/content/registry";

interface ContentArticlePageProps {
  title: string;
  subtitle?: string;
  difficulty: Difficulty;
  contentId?: string;
  sections: MarkdownSection[];
  searchable?: boolean;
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
function MarkdownSectionList({
  sections,
  searchable,
}: {
  sections: ArticleSection[];
  searchable: boolean;
}) {
  return (
    <div className="space-y-8">
      {sections.map((section, index) => (
        <section key={section.label ?? index}>
          {section.label ? (
            <h2
              id={section.id}
              className="mb-3 text-lg font-semibold text-gray-700 dark:text-gray-200"
            >
              {section.label}
              {section.id ? (
                <a
                  className={ANCHOR_CLASS}
                  href={`#${section.id}`}
                  aria-label="Link to this section"
                >
                  #
                </a>
              ) : null}
            </h2>
          ) : null}
          <MarkdownRenderer html={section.html} searchable={searchable} />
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
  searchable = true,
  emptyText = "No documentation available yet.",
  moreSections = [],
  moreTitle = "More",
  codeFiles = [],
  diagrams = [],
}: ContentArticlePageProps) {
  const registry = buildRegistry();
  const item = [
    ...registry.theory,
    ...registry.patterns,
    ...registry.lldProjects,
    ...registry.hldConcepts,
    ...registry.hldProjects,
    ...registry.genaiConcepts,
    ...registry.genaiLLD,
    ...registry.genaiHLD,
    ...registry.codingTopics,
    ...registry.caseStudies,
  ].find((candidate) => candidate.id === contentId);
  const articleSearchable =
    searchable &&
    (!item ||
      (item.status !== "coming-soon" && !getDraftHrefs().has(item.href)));

  // One page-scoped pass: heading ids stay unique across every Markdown file the
  // article renders, and the contents list is built from the same ids.
  const reservedIds = [
    ...(diagrams.length > 0 ? ["page-diagrams"] : []),
    ...(codeFiles.length > 0 ? ["code"] : []),
  ];
  const outline = buildArticleOutline(sections, moreSections, { reservedIds });
  const tocGroups = buildTocGroups(outline, {
    hasDiagrams: diagrams.length > 0,
    hasCode: codeFiles.length > 0,
  });
  const tocEntryCount = tocGroups.reduce(
    (count, group) => count + (group.id ? 1 : 0) + group.items.length,
    0
  );
  const hasToc = tocEntryCount >= MIN_TOC_HEADINGS;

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
        {hasToc ? <Toc groups={tocGroups} /> : null}

        <div className="min-w-0 flex-1">
          {outline.sections.length > 0 ? (
            <MarkdownSectionList
              sections={outline.sections}
              searchable={articleSearchable}
            />
          ) : (
            <p className="text-gray-500 dark:text-gray-400">{emptyText}</p>
          )}

          {outline.moreSections.length > 0 ? (
            <div className="mt-10 border-t pt-8">
              <h2 className="mb-6 text-xl font-bold text-gray-800 dark:text-gray-100">
                {moreTitle}
              </h2>
              <MarkdownSectionList sections={outline.moreSections} searchable={articleSearchable} />
            </div>
          ) : null}

          {diagrams.length > 0 ? (
            <div className="mt-10 border-t pt-8">
              <h2
                id="page-diagrams"
                className="mb-6 text-xl font-bold text-gray-800 dark:text-gray-100"
              >
                Diagrams
                <a
                  className={ANCHOR_CLASS}
                  href="#page-diagrams"
                  aria-label="Link to this section"
                >
                  #
                </a>
              </h2>
              <DiagramList diagrams={diagrams} />
            </div>
          ) : null}

          {codeFiles.length > 0 ? (
            <div className="mt-10 border-t pt-8">
              <h2
                id="code"
                className="mb-6 text-xl font-bold text-gray-800 dark:text-gray-100"
              >
                Code
                <a
                  className={ANCHOR_CLASS}
                  href="#code"
                  aria-label="Link to this section"
                >
                  #
                </a>
              </h2>
              <CodeTabs languages={codeFiles} idPrefix="code" />
            </div>
          ) : null}

          <PrevNext contentId={contentId} />
        </div>
      </div>
    </div>
  );
}
