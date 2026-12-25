import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import {
  listProblemBankProblems,
  listProblemBankProblemsByTopic,
} from "@/content/registry";
import { loadProblemBankProblemContent } from "@/content/coding-topic";
import { ContentArticlePage } from "@/components/content/ContentArticlePage";
import {
  articleDescriptionFromMarkdown,
  buildArticleMetadata,
} from "@/lib/article-metadata";
import { trackTitle } from "@/lib/route-titles";

interface Props {
  params: { topic: string; problem: string };
}

function findProblem(params: Props["params"]) {
  const problems = listProblemBankProblemsByTopic(params.topic);
  const index = problems.findIndex((item) => item.slug === params.problem);
  if (index === -1) return null;

  return {
    problem: problems[index],
    prev: index > 0 ? problems[index - 1] : null,
    next: index < problems.length - 1 ? problems[index + 1] : null,
  };
}

export function generateStaticParams() {
  return listProblemBankProblems().map((problem) => ({
    topic: problem.topic,
    problem: problem.slug,
  }));
}

const JOINING_WORDS = new Set(["And", "Of", "Vs", "To", "For", "The", "In", "On", "Or"]);

/** Lower-cases joining words after the first word so titles read "Search in Rotated Array". */
function practiceTitle(title: string): string {
  return title
    .split(" ")
    .map((word, index) => (index > 0 && JOINING_WORDS.has(word) ? word.toLowerCase() : word))
    .join(" ");
}

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const found = findProblem(params);
  if (!found) return {};

  return buildArticleMetadata({
    title: trackTitle(`${practiceTitle(found.problem.title)} Practice`, "coding"),
    href: found.problem.href,
    description: await articleDescriptionFromMarkdown(
      found.problem.markdownFile,
      found.problem.href
    ),
  });
}

export default async function CodingPracticeProblemRoute({ params }: Props) {
  const found = findProblem(params);
  if (!found) notFound();

  const loaded = await loadProblemBankProblemContent(found.problem);
  if (!loaded) notFound();

  const { problem, prev, next } = found;

  return (
    <div>
      <div className="mb-4">
        <Link
          href={`/coding/practice/${problem.topic}`}
          className="text-sm text-muted hover:text-foreground"
        >
          ← {problem.topicTitle}
        </Link>
      </div>

      <ContentArticlePage
        title={problem.title}
        subtitle={problem.topicTitle}
        difficulty={problem.difficulty}
        contentId={problem.id}
        sections={[loaded.section]}
        codeFiles={loaded.codeFiles}
        emptyText="Content coming soon."
      />

      {prev || next ? (
        <nav
          aria-label="Problem navigation"
          className="mt-12 flex flex-wrap items-stretch justify-between gap-3 border-t border-border pt-6"
        >
          {prev ? (
            <div className="min-w-0 flex-1 text-left">
              <Link
                href={prev.href}
                className="block rounded-md border border-border px-3 py-2 hover:border-accent"
                aria-label={`Previous problem: ${prev.title}`}
              >
                <span className="block text-xs uppercase tracking-wide text-muted">
                  Previous
                </span>
                <span className="mt-1 block text-sm font-medium text-foreground">
                  {prev.title}
                </span>
              </Link>
            </div>
          ) : (
            <span className="min-w-0 flex-1" aria-hidden="true" />
          )}
          {next ? (
            <div className="min-w-0 flex-1 sm:text-right">
              <Link
                href={next.href}
                className="block rounded-md border border-border px-3 py-2 hover:border-accent"
                aria-label={`Next problem: ${next.title}`}
              >
                <span className="block text-xs uppercase tracking-wide text-muted">
                  Next
                </span>
                <span className="mt-1 block text-sm font-medium text-foreground">
                  {next.title}
                </span>
              </Link>
            </div>
          ) : null}
        </nav>
      ) : null}
    </div>
  );
}
