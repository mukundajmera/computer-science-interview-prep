import type { ScoreBand } from "@/content/quiz-parser";

/** One scored-quiz attempt, as stored in localStorage by the quiz runner */
export interface QuizAttempt {
  date: string;
  score: number;
  total: number;
  sections?: Record<string, { correct: number; total: number }>;
  missed?: number[];
}

/**
 * Pick the scoring band for a score, using the scoring table parsed from the
 * quiz files (see extractScoreBands in quiz-parser). Bands are checked in
 * order; a score outside every range falls back to the last (lowest) band.
 */
export function bandForScore(
  bands: ScoreBand[],
  score: number,
  total: number
): ScoreBand | null {
  if (bands.length === 0 || total <= 0) return null;
  const percentage = (score / total) * 100;
  for (const band of bands) {
    const [min, max] = band.percentage
      .replace("%", "")
      .split("-")
      .map(Number);
    if (Number.isFinite(min) && Number.isFinite(max) && percentage >= min && percentage <= max) {
      return band;
    }
  }
  return bands[bands.length - 1];
}

/** The attempt with the highest score (first one wins ties), or null */
export function getBestAttempt(attempts: QuizAttempt[]): QuizAttempt | null {
  let best: QuizAttempt | null = null;
  for (const attempt of attempts) {
    if (!best || attempt.score > best.score) best = attempt;
  }
  return best;
}

/**
 * Local storage of scored-quiz results. Uses the same per-quiz key and
 * attempt shape the interactive quiz runner has always written, so existing
 * results keep working.
 */
export function quizResultsKey(slug: string): string {
  return `quiz-progress-${slug}`;
}

export function loadQuizAttempts(slug: string): QuizAttempt[] {
  if (typeof window === "undefined") return [];
  try {
    const raw = window.localStorage.getItem(quizResultsKey(slug));
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    if (!Array.isArray(parsed)) return [];
    return parsed.filter(
      (attempt): attempt is QuizAttempt =>
        typeof attempt === "object" &&
        attempt !== null &&
        typeof attempt.score === "number" &&
        typeof attempt.total === "number"
    );
  } catch {
    return [];
  }
}
