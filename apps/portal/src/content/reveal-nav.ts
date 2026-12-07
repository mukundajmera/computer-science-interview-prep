import { interviewNav, type InterviewNavProblem, type InterviewNavLink } from "./interview-nav";
import { neighborsOf } from "./neighbors";

export interface QuizAnswerNavEntry {
  slug: string;
  title: string;
  hasAnswers: boolean;
}

type Nav = { prev: InterviewNavLink | null; next: InterviewNavLink | null };

/**
 * Previous and next quiz answer page. Only quizzes that have answers have a
 * reveal page, so the chain skips the rest; it follows the quiz index order.
 */
export function quizAnswerNav(quizzes: readonly QuizAnswerNavEntry[], slug: string): Nav {
  const withAnswers = quizzes.filter((q) => q.hasAnswers);
  const { prev, next } = neighborsOf(withAnswers, (q) => q.slug === slug);
  const link = (q: QuizAnswerNavEntry): InterviewNavLink => ({
    href: `/reveal/quiz-answer/${q.slug}`,
    title: q.title,
  });
  return { prev: prev && link(prev), next: next && link(next) };
}

/** Previous and next solution page in the same interview track. */
export function solutionNav(problems: readonly InterviewNavProblem[], type: string, slug: string): Nav {
  return interviewNav(problems, type, slug, "/reveal/solution");
}
