/**
 * SM-2 style spaced repetition scheduling for flashcards.
 *
 * Pure functions only; every entry point takes the current time as an
 * argument so tests never touch the real clock. Grades map onto SM-2
 * quality scores: again = 1, hard = 3, good = 4, easy = 5.
 *
 * Day-granularity scheduling: "again" keeps the card due immediately
 * (relearn in the same session); "easy" grows the interval by an extra
 * 30 percent on top of the ease factor.
 */

export type ReviewGrade = "again" | "hard" | "good" | "easy";

export const REVIEW_GRADES: ReviewGrade[] = ["again", "hard", "good", "easy"];

export interface CardReviewState {
  /** SM-2 ease factor, floored at 1.3 */
  easeFactor: number;
  /** Current interval in whole days */
  intervalDays: number;
  /** Consecutive successful recalls (reset by "again") */
  repetitions: number;
  /** ISO timestamp when the card is next due */
  dueAt: string;
  /** ISO timestamp of the most recent review */
  lastReviewedAt: string;
}

const QUALITY: Record<ReviewGrade, number> = {
  again: 1,
  hard: 3,
  good: 4,
  easy: 5,
};

const MIN_EASE_FACTOR = 1.3;
const EASY_BONUS = 1.3;
const DAY_MS = 24 * 60 * 60 * 1000;

/** A card that has never been reviewed is due right away */
export function newCardState(now: Date): CardReviewState {
  return {
    easeFactor: 2.5,
    intervalDays: 0,
    repetitions: 0,
    dueAt: now.toISOString(),
    lastReviewedAt: now.toISOString(),
  };
}

/** Schedule the next review from the previous state, grade and time */
export function scheduleReview(
  previous: CardReviewState | null | undefined,
  grade: ReviewGrade,
  now: Date
): CardReviewState {
  const state = previous ?? newCardState(now);
  const q = QUALITY[grade];

  let easeFactor =
    state.easeFactor + (0.1 - (5 - q) * (0.08 + (5 - q) * 0.02));
  easeFactor = Math.max(MIN_EASE_FACTOR, Math.round(easeFactor * 100) / 100);

  let repetitions: number;
  let intervalDays: number;
  if (q < 3) {
    repetitions = 0;
    intervalDays = 0;
  } else {
    repetitions = state.repetitions + 1;
    if (repetitions === 1) {
      intervalDays = 1;
    } else if (repetitions === 2) {
      intervalDays = 6;
    } else {
      intervalDays = Math.max(
        1,
        Math.round(state.intervalDays * easeFactor)
      );
    }
    if (grade === "easy") {
      intervalDays = Math.max(1, Math.round(intervalDays * EASY_BONUS));
    }
  }

  const dueAt = new Date(now.getTime() + intervalDays * DAY_MS);
  return {
    easeFactor,
    intervalDays,
    repetitions,
    dueAt: dueAt.toISOString(),
    lastReviewedAt: now.toISOString(),
  };
}

/** True when the card is due at the given time */
export function isDue(state: CardReviewState, now: Date): boolean {
  return new Date(state.dueAt).getTime() <= now.getTime();
}

/** Ids of cards due now: never-reviewed cards count as due */
export function dueCardIds(
  reviews: Record<string, CardReviewState>,
  cardIds: string[],
  now: Date
): string[] {
  return cardIds.filter((id) => {
    const state = reviews[id];
    return !state || isDue(state, now);
  });
}

/** Count of cards due now, for badges and the Due today queue */
export function countDue(
  reviews: Record<string, CardReviewState>,
  cardIds: string[],
  now: Date
): number {
  return dueCardIds(reviews, cardIds, now).length;
}
