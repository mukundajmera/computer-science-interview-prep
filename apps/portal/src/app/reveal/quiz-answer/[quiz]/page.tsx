import { notFound } from "next/navigation";
import { MarkdownRenderer } from "@/components/content/MarkdownRenderer";
import { listQuizAnswerSlugs, listQuizEntries } from "@/content/quizzes";
import { quizAnswerNav } from "@/content/reveal-nav";
import { SiblingNav } from "@/components/content/SiblingNav";
import { slugToTitle } from "@/lib/utils";
import { renderStaticRevealMarkdown } from "@/content/static-reveal";

interface Props {
  params: { quiz: string };
}

export function generateStaticParams() {
  return listQuizAnswerSlugs().map((quiz) => ({ quiz }));
}

export default async function StaticQuizAnswerRevealPage({ params }: Props) {
  const html = await renderStaticRevealMarkdown(
    {
      kind: "quiz-answer",
      slug: params.quiz,
    },
    `/reveal/quiz-answer/${params.quiz}`
  );
  if (!html) notFound();

  const nav = quizAnswerNav(listQuizEntries(), params.quiz);

  return (
    <>
      <article data-reveal-content="">
        <MarkdownRenderer html={html} />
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
