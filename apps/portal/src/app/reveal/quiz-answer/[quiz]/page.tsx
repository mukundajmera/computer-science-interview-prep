import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { MarkdownRenderer } from "@/components/content/MarkdownRenderer";
import { DifficultyBadge } from "@/components/content/DifficultyBadge";
import { buildArticleOutline } from "@/content/heading-anchors";
import { getQuizEntry, listQuizAnswerSlugs, listQuizEntries } from "@/content/quizzes";
import { quizAnswerNav } from "@/content/reveal-nav";
import { SiblingNav } from "@/components/content/SiblingNav";
import { slugToTitle } from "@/lib/utils";
import { renderStaticRevealMarkdown } from "@/content/static-reveal";
import { pageMetadata } from "@/lib/page-metadata";
import { quizAnswersMeta } from "@/lib/route-titles";

interface Props {
  params: { quiz: string };
}

export function generateStaticParams() {
  return listQuizAnswerSlugs().map((quiz) => ({ quiz }));
}

export function generateMetadata({ params }: Props): Metadata {
  const quiz = listQuizEntries().find((q) => q.slug === params.quiz);
  if (!quiz) return {};
  return pageMetadata(
    `/reveal/quiz-answer/${params.quiz}`,
    quizAnswersMeta(quiz.title),
    { index: false, follow: true }
  );
}


export default async function StaticQuizAnswerRevealPage({ params }: Props) {
  const reveal = await renderStaticRevealMarkdown(
    {
      kind: "quiz-answer",
      slug: params.quiz,
    },
    `/reveal/quiz-answer/${params.quiz}`
  );
  if (!reveal) notFound();

  const quiz = getQuizEntry(params.quiz);
  const outline = buildArticleOutline([{ html: reveal.html }], [], { demote: false });
  const nav = quizAnswerNav(listQuizEntries(), params.quiz);

  return (
    <>
      {quiz?.difficulty ? (
        <div className="mb-4">
          <DifficultyBadge difficulty={quiz.difficulty} />
        </div>
      ) : null}
      <article data-pagefind-ignore="" data-reveal-content="">
        <MarkdownRenderer html={outline.sections[0]?.html ?? reveal.html} searchable={false} />
      </article>
      <SiblingNav
        kind="answer"
        prev={nav.prev}
        next={nav.next}
        backHref={`/quizzes/${params.quiz}`}
        backLabel={`Back to the ${slugToTitle(params.quiz)} quiz`}
      />
    </>
  );
}
