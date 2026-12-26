import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { loadFile } from "@/content/loader";
import { renderPortalMarkdown } from "@/content/portal-markdown";
import { getQuizEntry, listQuizEntries, listQuizSlugs } from "@/content/quizzes";
import { neighborsOf } from "@/content/neighbors";
import { SiblingNav } from "@/components/content/SiblingNav";
import { QuizViewer } from "@/components/interview/QuizViewer";
import { getStructuredQuiz } from "@/content/quiz-parser";
import { renderQuizMarkdown } from "@/content/quiz-render";
import { BestScoreBadge } from "../best-score-badge";
import { DifficultyBadge } from "@/components/content/DifficultyBadge";
import { pageMetadata } from "@/lib/page-metadata";
import { quizMeta } from "@/lib/route-titles";

interface Props {
  params: { quiz: string };
}

export function generateStaticParams() {
  return listQuizSlugs().map((quiz) => ({ quiz }));
}

export function generateMetadata({ params }: Props): Metadata {
  const quiz = getQuizEntry(params.quiz);
  if (!quiz) return {};
  return pageMetadata(`/quizzes/${params.quiz}`, quizMeta(quiz.title));
}


export default async function QuizPage({ params }: Props) {
  const quiz = getQuizEntry(params.quiz);
  if (!quiz) notFound();

  const quizRaw = loadFile(quiz.markdownFile);
  if (!quizRaw) notFound();

  const { html: quizHtml } = await renderPortalMarkdown(
    quizRaw,
    quiz.markdownFile,
    `/quizzes/${params.quiz}`
  );
  
  let structuredQuiz = null;
  if (quiz.hasAnswers) {
      // Intentionally do not catch error so the build fails if the answer count mismatches
      const answerFile = quiz.answerMarkdownFile ?? quiz.markdownFile;
      structuredQuiz = await renderQuizMarkdown(getStructuredQuiz(params.quiz), async (md, kind) =>
        (
          await renderPortalMarkdown(
            md,
            kind === "explanation" ? answerFile : quiz.markdownFile,
            `/quizzes/${params.quiz}`
          )
        ).html
      );
  }

  const { prev, next } = neighborsOf(listQuizEntries(), (entry) => entry.slug === params.quiz);

  return (
    <div data-pagefind-body="">
      <div className="mb-4 flex flex-wrap items-center gap-3">
        <h1 className="text-2xl font-bold">
          📋 {quiz.title}
        </h1>
        <DifficultyBadge difficulty={quiz.difficulty ?? "intermediate"} />
      </div>
      <BestScoreBadge
        slug={params.quiz}
        total={structuredQuiz?.questions.length ?? 0}
        bands={structuredQuiz?.bands ?? []}
      />
      <QuizViewer
        quizHtml={quizHtml}
        answersHref={quiz.hasAnswers ? `../../reveal/quiz-answer/${params.quiz}/` : null}
        structuredQuiz={structuredQuiz}
      />
      <SiblingNav
        kind="quiz"
        prev={prev && { href: prev.href, title: prev.title }}
        next={next && { href: next.href, title: next.title }}
        backHref="/quizzes"
        backLabel="All quizzes"
      />
    </div>
  );
}
