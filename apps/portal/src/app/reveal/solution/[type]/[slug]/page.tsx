import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { MarkdownRenderer } from "@/components/content/MarkdownRenderer";
import { DiagramList } from "@/components/content/DiagramList";
import { DifficultyBadge } from "@/components/content/DifficultyBadge";
import { buildArticleOutline } from "@/content/heading-anchors";
import { listInterviewProblems } from "@/content/interviews";
import { renderStaticRevealMarkdown } from "@/content/static-reveal";
import { solutionNav } from "@/content/reveal-nav";
import { SiblingNav } from "@/components/content/SiblingNav";
import { pageMetadata } from "@/lib/page-metadata";
import { solutionRevealMeta } from "@/lib/route-titles";

interface Props {
  params: { type: string; slug: string };
}

export function generateStaticParams() {
  return listInterviewProblems().map((problem) => ({
    type: problem.type,
    slug: problem.slug,
  }));
}

export function generateMetadata({ params }: Props): Metadata {
  const problem = listInterviewProblems().find((p) => p.type === params.type && p.slug === params.slug);
  if (!problem) return {};
  return pageMetadata(
    `/reveal/solution/${params.type}/${params.slug}`,
    solutionRevealMeta(problem.title, problem.type),
    { index: false, follow: true }
  );
}


export default async function StaticSolutionRevealPage({ params }: Props) {
  const problem = listInterviewProblems().find(
    (candidate) => candidate.type === params.type && candidate.slug === params.slug
  );
  if (!problem) notFound();

  const reveal = await renderStaticRevealMarkdown(
    {
      kind: "solution",
      type: problem.type,
      slug: problem.slug,
    },
    `/reveal/solution/${problem.type}/${problem.slug}`
  );
  if (!reveal) notFound();

  const outline = buildArticleOutline([{ html: reveal.html }], [], { demote: false });
  const nav = solutionNav(listInterviewProblems(), problem.type, problem.slug);

  return (
    <>
      <div className="mb-4">
        <DifficultyBadge difficulty={problem.difficulty} />
      </div>
      <article data-pagefind-ignore="" data-reveal-content="">
        <MarkdownRenderer html={outline.sections[0]?.html ?? reveal.html} searchable={false} />
        <DiagramList diagrams={reveal.diagrams} />
      </article>
      <SiblingNav
        kind="solution"
        prev={nav.prev}
        next={nav.next}
        backHref={`/interview/${problem.type}/${problem.slug}`}
        backLabel="Back to the interview session"
      />
    </>
  );
}
