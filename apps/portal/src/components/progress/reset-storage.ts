import { STORAGE_KEY } from "@/lib/progress-schema";

const THEME_KEY = "sdp-theme";
const FLASHCARD_PROGRESS_PREFIX = "flashcard-progress-";
const QUIZ_PROGRESS_PREFIX = "quiz-progress-";
const LEARNING_PATH_PROGRESS_PREFIX = "learning_path_progress_";
const INTERVIEW_SESSION_PREFIX = "interview-session-";
const TASKLIST_PROGRESS_PREFIX = "tasklist-";

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

function isPortalResettableKey(key: string): boolean {
  if (key === THEME_KEY) return false;
  return (
    key === STORAGE_KEY ||
    key.startsWith(FLASHCARD_PROGRESS_PREFIX) ||
    key.startsWith(QUIZ_PROGRESS_PREFIX) ||
    key.startsWith(LEARNING_PATH_PROGRESS_PREFIX) ||
    key.startsWith(INTERVIEW_SESSION_PREFIX) ||
    key.startsWith(TASKLIST_PROGRESS_PREFIX)
  );
}

/** Return `window.localStorage` when accessible, or `null` if blocked or absent. */
export function browserStorage(): Storage | null {
  if (typeof window === "undefined") return null;
  try {
    return window.localStorage;
  } catch {
    return null;
  }
}

/**
 * Remove every portal progress key (`sdp-progress`, `flashcard-progress-*`,
 * `quiz-progress-*`, `learning_path_progress_*`, `interview-session-*`,
 * `tasklist-*`) while keeping `sdp-theme` and any unrelated keys untouched.
 */
export function resetAll(storage: Storage | null | undefined): void {
  if (!storage) return;

  const keysToRemove: string[] = [];
  try {
    for (let i = 0; i < storage.length; i++) {
      const key = storage.key(i);
      if (key !== null && isPortalResettableKey(key)) {
        keysToRemove.push(key);
      }
    }
  } catch {
    return;
  }

  for (const key of keysToRemove) {
    try {
      storage.removeItem(key);
    } catch {
      // Continue clearing remaining keys if one removal fails.
    }
  }
}

/**
 * Clear grades (`flashcard-progress-<deckId>`) and SM-2 review schedules in
 * `sdp-progress.reviews.cards` for one deck, keeping other decks and article
 * completion progress intact.
 */
export function resetDeck(
  storage: Storage | null | undefined,
  deckId: string
): void {
  if (!storage) return;

  try {
    storage.removeItem(`${FLASHCARD_PROGRESS_PREFIX}${deckId}`);
  } catch {
    // Ignore blocked or read-only storage.
  }

  try {
    const raw = storage.getItem(STORAGE_KEY);
    if (!raw) return;
    const parsed: unknown = JSON.parse(raw);
    if (
      !isRecord(parsed) ||
      !isRecord(parsed.reviews) ||
      !isRecord(parsed.reviews.cards)
    ) {
      return;
    }

    const prefix = `flashcard:${deckId}:`;
    const nextCards: Record<string, unknown> = {};
    let removedAny = false;

    for (const [key, value] of Object.entries(parsed.reviews.cards)) {
      if (key.startsWith(prefix)) {
        removedAny = true;
      } else {
        nextCards[key] = value;
      }
    }

    if (removedAny) {
      parsed.reviews = { ...parsed.reviews, cards: nextCards };
      storage.setItem(STORAGE_KEY, JSON.stringify(parsed));
    }
  } catch {
    // Ignore corrupt JSON or storage write failures.
  }
}

/** Clear all saved attempts for one quiz (`quiz-progress-<slug>`). */
export function resetQuiz(
  storage: Storage | null | undefined,
  slug: string
): void {
  if (!storage) return;
  try {
    storage.removeItem(`${QUIZ_PROGRESS_PREFIX}${slug}`);
  } catch {
    // Ignore blocked or read-only storage.
  }
}

/** Clear all checked milestones for one learning path (`learning_path_progress_<pathId>`). */
export function resetPath(
  storage: Storage | null | undefined,
  pathId: string
): void {
  if (!storage) return;
  try {
    storage.removeItem(`${LEARNING_PATH_PROGRESS_PREFIX}${pathId}`);
  } catch {
    // Ignore blocked or read-only storage.
  }
}

/** Clear saved step, timer, and notes for one interview session (`interview-session-<type>-<slug>`). */
export function resetInterviewSession(
  storage: Storage | null | undefined,
  type: string,
  slug: string
): void {
  if (!storage) return;
  try {
    storage.removeItem(`${INTERVIEW_SESSION_PREFIX}${type}-${slug}`);
  } catch {
    // Ignore blocked or read-only storage.
  }
}

/** Clear all checked items for one resource checklist (`tasklist-<route>`). */
export function resetTaskList(
  storage: Storage | null | undefined,
  route: string
): void {
  if (!storage) return;
  try {
    storage.removeItem(`${TASKLIST_PROGRESS_PREFIX}${route}`);
  } catch {
    // Ignore blocked or read-only storage.
  }
}
