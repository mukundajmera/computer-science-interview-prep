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
 * quiz files (see extractScoreBands in quiz-parser). The highest band threshold
 * not exceeding the score is selected, or the lowest threshold if none match.
 */
export function bandForScore(
  bands: ScoreBand[],
  score: number,
  total: number
): ScoreBand | null {
  if (bands.length === 0 || total <= 0) return null;
  const percentage = (score / total) * 100;
  let lowestBand: ScoreBand | null = null;
  let matchingBand: ScoreBand | null = null;
  let lowestThreshold = Number.POSITIVE_INFINITY;
  let matchingThreshold = Number.NEGATIVE_INFINITY;

  for (const band of bands) {
    const threshold = parseFloat(band.percentage);
    if (!Number.isFinite(threshold)) continue;
    if (threshold < lowestThreshold) {
      lowestBand = band;
      lowestThreshold = threshold;
    }
    if (threshold <= percentage && threshold > matchingThreshold) {
      matchingBand = band;
      matchingThreshold = threshold;
    }
  }

  return matchingBand ?? lowestBand;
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
