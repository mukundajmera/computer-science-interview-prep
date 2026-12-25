import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { MarkdownRenderer } from "@/components/content/MarkdownRenderer";
import { PageHeader } from "@/components/content/PageHeader";
import { buildArticleOutline } from "@/content/heading-anchors";
import { listInterviewProblems } from "@/content/interviews";
import { loadFile } from "@/content/loader";
import { renderPortalMarkdown } from "@/content/portal-markdown";
import { getPortalGuide, PORTAL_GUIDES } from "@/content/route-manifest";
import { pageMetadata } from "@/lib/page-metadata";

interface Props {
  params: {
    guide: string;
  };
}

export function generateStaticParams() {
  return PORTAL_GUIDES.map((guide) => ({
    guide: guide.slug,
  }));
}

export function generateMetadata({ params }: Props): Metadata {
  const guide = getPortalGuide(params.guide);
  if (!guide) return {};
  return pageMetadata(guide.href, {
    title: guide.title,
    description: guide.description,
  });
}

export default async function GuideDetailPage({ params }: Props) {
  const guide = getPortalGuide(params.guide);
  if (!guide) notFound();

  const raw = loadFile(guide.markdownFile);
  if (!raw) notFound();

  const { html } = await renderPortalMarkdown(
    raw,
    guide.markdownFile,
    guide.href,
    {
      solutionEntries: listInterviewProblems(),
    }
  );

  const outline = buildArticleOutline([{ html }]);

  return (
    <div>
      <div className="mb-5">
        <p className="mb-1 text-sm font-medium text-blue-700 dark:text-blue-400">
          {guide.section}
        </p>
        <PageHeader title={guide.title} description={guide.description} />
      </div>

      <MarkdownRenderer html={outline.sections[0]?.html ?? html} />

      <div className="mt-8 flex flex-wrap gap-6 border-t border-border pt-4 text-sm font-medium">
        <Link
          href={guide.sectionHref}
          className="text-blue-600 hover:underline dark:text-blue-400"
        >
          ← Back to {guide.section}
        </Link>
        <Link
          href="/guides"
          className="text-blue-600 hover:underline dark:text-blue-400"
        >
          All guides
        </Link>
      </div>
    </div>
  );
}
