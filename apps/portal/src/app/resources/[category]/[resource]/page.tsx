import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { MarkdownRenderer } from "@/components/content/MarkdownRenderer";
import { DifficultyBadge } from "@/components/content/DifficultyBadge";
import { TaskListProgress } from "@/components/content/TaskListProgress";
import { loadFile } from "@/content/loader";
import { buildArticleOutline } from "@/content/heading-anchors";
import { listInterviewProblems } from "@/content/interviews";
import { renderPortalMarkdown } from "@/content/portal-markdown";
import { resourceNav } from "@/content/resource-nav";
import { SiblingNav } from "@/components/content/SiblingNav";
import {
  getResourceEntry,
  getResourceEntryAllowedRoots,
  listResourceEntries,
} from "@/content/resources";
import { pageMetadata } from "@/lib/page-metadata";
import { resourceDetailMeta } from "@/lib/route-titles";
import { getResourceCategory } from "@/content/resources";

interface Props {
  params: {
    category: string;
    resource: string;
  };
}

export function generateStaticParams() {
  return listResourceEntries().map((entry) => ({
    category: entry.categorySlug,
    resource: entry.markdownFile.split("/").pop()?.replace(/\.md$/, "") ?? "",
  }));
}

export function generateMetadata({ params }: Props): Metadata {
  const entry = getResourceEntry(params.category, params.resource);
  if (!entry) return {};
  const category = getResourceCategory(entry.categorySlug);
  return pageMetadata(entry.href, resourceDetailMeta(entry.title, category?.label ?? "Resource"));
}


export default async function ResourceDetailPage({ params }: Props) {
  const entry = getResourceEntry(params.category, params.resource);
  if (!entry) notFound();

  const raw = loadFile(entry.markdownFile, {
    allowedRoots: getResourceEntryAllowedRoots(entry),
  });
  if (!raw) notFound();

  const { html } = await renderPortalMarkdown(
    raw,
    entry.markdownFile,
    entry.href,
    {
      solutionEntries: listInterviewProblems(),
    }
  );

  const outline = buildArticleOutline([{ html }]);
  const nav = resourceNav(listResourceEntries(), entry.href);

  return (
    <div>
      <div className="mb-5">
        <div className="flex flex-wrap items-center gap-2">
          <p className="text-sm font-medium text-blue-700 dark:text-blue-400">{entry.category}</p>
          {entry.difficulty ? <DifficultyBadge difficulty={entry.difficulty} /> : null}
        </div>
        <h1 className="mt-1 text-2xl font-bold">{entry.title}</h1>
      </div>
      <TaskListProgress route={entry.href}>
        <MarkdownRenderer html={outline.sections[0]?.html ?? html} />
      </TaskListProgress>
      <SiblingNav
        kind="resource"
        prev={nav.prev}
        next={nav.next}
        backHref={`/resources/${entry.categorySlug}`}
        backLabel={`Back to ${entry.category}`}
      />
    </div>
  );
}
