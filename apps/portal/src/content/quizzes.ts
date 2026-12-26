import { fileExists, listMarkdownFiles, loadFile } from "@/content/loader";
import { QUIZ_ORDER } from "@/content/prereq-order";
import { isBlockedBySourceProvenance } from "@/content/source-provenance";
import type { Difficulty } from "@/content/types";
import { slugToTitle } from "@/lib/utils";

export interface QuizEntry {
  id: string;
  slug: string;
  title: string;
  href: string;
  markdownFile: string;
  answerMarkdownFile: string | null;
  hasAnswers: boolean;
  difficulty?: Difficulty;
  icon: string;
  actionLabel: string;
}

let cachedQuizEntries: QuizEntry[] | null = null;

const QUIZ_TITLES: Record<string, string> = {
  "os-concurrency": "OS & Concurrency Quiz",
  "rag-vector-db": "RAG and Vector DB Quiz",
};

export function parseQuizDifficulty(markdown: string | null): Difficulty {
  if (!markdown) return "intermediate";

  const headerEnd = markdown.search(/\r?\n(?:---|#{2,}\s)/);
  const header = headerEnd === -1 ? markdown : markdown.slice(0, headerEnd);

  const wordMatch = header.match(/difficulty:\s*([^\r\n]+)/i);
  if (wordMatch) {
    const label = wordMatch[1].toLowerCase();
    if (/\b(?:easy|beginner)\b/.test(label)) return "beginner";
    if (/\bmedium\b/.test(label)) return "intermediate";
    if (/\b(?:hard|advanced)\b/.test(label)) return "advanced";
  }

  const stars = (header.match(/⭐/g) ?? []).length;
  if (stars === 1) return "beginner";
  if (stars === 2 || stars === 3) return "intermediate";
  if (stars >= 4) return "advanced";

  return "intermediate";
}

const QUIZ_LEVEL_RANK: Readonly<Record<Difficulty, number>> = {
  beginner: 0,
  intermediate: 1,
  advanced: 2,
};

function quizOrderRank(slug: string): number {
  const index = QUIZ_ORDER.indexOf(slug);
  return index === -1 ? Number.MAX_SAFE_INTEGER : index;
}

export function listQuizEntries(): QuizEntry[] {
  if (cachedQuizEntries) return cachedQuizEntries;

  cachedQuizEntries = listMarkdownFiles("quizzes")
    .filter((file) => file.endsWith("-quiz.md"))
    .filter((file) => !isBlockedBySourceProvenance(`quizzes/${file}`))
    .map((file) => {
      const slug = file.replace(/-quiz\.md$/, "");
      const markdownFile = `quizzes/${file}`;
      const answerMarkdownFile = `quizzes/answers/${slug}-answers.md`;
      const hasAnswers =
        fileExists(answerMarkdownFile) &&
        !isBlockedBySourceProvenance(answerMarkdownFile);
      return {
        id: `quiz-${slug}`,
        slug,
        title: QUIZ_TITLES[slug] ?? `${slugToTitle(slug)} Quiz`,
        href: `/quizzes/${slug}`,
        markdownFile,
        answerMarkdownFile: hasAnswers ? answerMarkdownFile : null,
        hasAnswers,
        difficulty: parseQuizDifficulty(loadFile(markdownFile)),
        icon: "📋",
        actionLabel: "Take quiz",
      };
    })
    .sort(
      (a, b) =>
        quizOrderRank(a.slug) - quizOrderRank(b.slug) ||
        QUIZ_LEVEL_RANK[a.difficulty ?? "intermediate"] -
          QUIZ_LEVEL_RANK[b.difficulty ?? "intermediate"] ||
        a.title.localeCompare(b.title)
    );

  return cachedQuizEntries;
}

export function listQuizSlugs(): string[] {
  return listQuizEntries().map((quiz) => quiz.slug);
}

export function listQuizAnswerSlugs(): string[] {
  return listQuizEntries()
    .filter((quiz) => quiz.hasAnswers)
    .map((quiz) => quiz.slug);
}

export function getQuizEntry(slug: string): QuizEntry | null {
  return listQuizEntries().find((quiz) => quiz.slug === slug) ?? null;
}
