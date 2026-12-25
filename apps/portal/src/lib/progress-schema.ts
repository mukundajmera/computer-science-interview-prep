export const STORAGE_KEY = "sdp-progress";
export const CURRENT_PROGRESS_VERSION = 1;

export const PROGRESS_ID_ALIASES: Record<string, string> = {
  "theory-system-design-fundamentals-ml-generalization": "genai-concept-ml-generalization",
};

export const REVIEWS_VERSION = 1;

/** One flashcard's scheduling state, mirroring CardReviewState in
 *  lib/spaced-repetition.ts (declared structurally to keep this module
 *  dependency-free). */
export interface StoredCardReview {
  easeFactor: number;
  intervalDays: number;
  repetitions: number;
  dueAt: string;
  lastReviewedAt: string;
}

/** Versioned spaced-repetition map, keyed by `flashcard:<deckId>:<cardId>` */
export interface ReviewsState {
  version: typeof REVIEWS_VERSION;
  cards: Record<string, StoredCardReview>;
}

export interface ProgressState {
  version: typeof CURRENT_PROGRESS_VERSION;
  completed: Record<string, string>;
  legacyCompleted: Record<string, string>;
  /** Present only once a review has been recorded; v1 data without it is
   *  preserved as-is (lazy, lossless migration). */
  reviews?: ReviewsState;
  /** Raw JSON values stored by the flashcard, quiz, learning-path, and interview views. */
  extras?: Record<string, string>;
}

export interface NormalizeProgressOptions {
  aliases?: Record<string, string>;
  knownIds?: Iterable<string>;
}

export function emptyProgressState(): ProgressState {
  return {
    version: CURRENT_PROGRESS_VERSION,
    completed: {},
    legacyCompleted: {},
  };
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

function isStoredCardReview(value: unknown): value is StoredCardReview {
  if (!isRecord(value)) return false;
  return (
    typeof value.easeFactor === "number" &&
    Number.isFinite(value.easeFactor) &&
    typeof value.intervalDays === "number" &&
    Number.isFinite(value.intervalDays) &&
    typeof value.repetitions === "number" &&
    Number.isFinite(value.repetitions) &&
    typeof value.dueAt === "string" &&
    Number.isFinite(new Date(value.dueAt).getTime()) &&
    typeof value.lastReviewedAt === "string" &&
    Number.isFinite(new Date(value.lastReviewedAt).getTime())
  );
}

/** Keep only well-formed card entries; drop anything else without failing */
function normalizeReviewsState(raw: unknown): ReviewsState | undefined {
  if (!isRecord(raw) || raw.version !== REVIEWS_VERSION || !isRecord(raw.cards)) {
    return undefined;
  }
  const cards: Record<string, StoredCardReview> = {};
  for (const [id, review] of Object.entries(raw.cards)) {
    if (isStoredCardReview(review)) cards[id] = review;
  }
  return { version: REVIEWS_VERSION, cards };
}

function mergeTimestamp(target: Record<string, string>, id: string, timestamp: string) {
  const timestampTime = new Date(timestamp).getTime();
  if (!Number.isFinite(timestampTime)) return;
  const existing = target[id];
  const existingTime = existing ? new Date(existing).getTime() : Number.NEGATIVE_INFINITY;
  if (!existing || !Number.isFinite(existingTime) || timestampTime > existingTime) {
    target[id] = timestamp;
  }
}

function ingestCompleted(
  state: ProgressState,
  sourceId: string,
  timestamp: unknown,
  options: Required<Pick<NormalizeProgressOptions, "aliases">> & {
    knownIds: Set<string> | null;
    preserveLegacy: boolean;
  }
) {
  if (typeof timestamp !== "string") return;
  const canonicalId = options.aliases[sourceId] ?? sourceId;
  if (options.knownIds && !options.knownIds.has(canonicalId)) {
    mergeTimestamp(state.legacyCompleted, sourceId, timestamp);
    return;
  }
  if (options.preserveLegacy && canonicalId === sourceId) {
    mergeTimestamp(state.legacyCompleted, sourceId, timestamp);
    return;
  }
  mergeTimestamp(state.completed, canonicalId, timestamp);
}

export function normalizeProgressState(
  // eslint-disable-next-line @typescript-eslint/no-explicit-any
  raw: any,
  options: NormalizeProgressOptions = {}
): ProgressState {
  const state = emptyProgressState();
  if (!isRecord(raw)) return state;

  const aliases = options.aliases ?? PROGRESS_ID_ALIASES;
  const knownIds = options.knownIds ? new Set(options.knownIds) : null;
  const normalizedOptions = { aliases, knownIds, preserveLegacy: false };

  if (raw.version === CURRENT_PROGRESS_VERSION) {
    if (isRecord(raw.completed)) {
      for (const [id, timestamp] of Object.entries(raw.completed)) {
        ingestCompleted(state, id, timestamp, normalizedOptions);
      }
    }
    if (isRecord(raw.legacyCompleted)) {
      for (const [id, timestamp] of Object.entries(raw.legacyCompleted)) {
        ingestCompleted(state, id, timestamp, { aliases, knownIds, preserveLegacy: true });
      }
    }
  } else {
    if (isRecord(raw)) {
      const possibleOldIds = Object.keys(raw).filter(k => k !== "completed" && k !== "legacyCompleted" && k !== "version" && k !== "reviews");
      if (possibleOldIds.length > 0 && !raw.completed) {
        for (const [id, timestamp] of Object.entries(raw)) {
          ingestCompleted(state, id, timestamp, normalizedOptions);
        }
      } else {
        if (isRecord(raw.completed)) {
          for (const [id, timestamp] of Object.entries(raw.completed)) {
            ingestCompleted(state, id, timestamp, normalizedOptions);
          }
        }
        if (isRecord(raw.legacyCompleted)) {
          for (const [id, timestamp] of Object.entries(raw.legacyCompleted)) {
            ingestCompleted(state, id, timestamp, { aliases, knownIds, preserveLegacy: true });
          }
        }
      }
    }
  }
  const reviews = normalizeReviewsState(raw.reviews);
  if (reviews) state.reviews = reviews;
  const extras = normalizeExtras(raw.extras);
  if (Object.keys(extras).length > 0) state.extras = extras;
  return state;
}

export function parseProgressState(
  raw: string | null,
  options?: NormalizeProgressOptions
): ProgressState {
  if (!raw) return emptyProgressState();
  try {
    return normalizeProgressState(JSON.parse(raw), options);
  } catch {
    return emptyProgressState();
  }
}

export type ParseProgressExportResult =
  | { ok: true; state: ProgressState }
  | { ok: false; error: string };

function isStringRecord(value: unknown): value is Record<string, string> {
  return (
    isRecord(value) && Object.values(value).every((v) => typeof v === "string")
  );
}

const EXTRA_KEY_PREFIXES = [
  "flashcard-progress-",
  "quiz-progress-",
  "learning_path_progress_",
  "interview-session-",
  "tasklist-",
];
const MAX_EXTRAS_SIZE = 2 * 1024 * 1024;

function isExtraKey(key: string): boolean {
  return EXTRA_KEY_PREFIXES.some((prefix) => key.startsWith(prefix));
}

function normalizeExtras(raw: unknown): Record<string, string> {
  if (!isRecord(raw)) return {};
  const extras: Record<string, string> = {};
  let size = 0;
  for (const [key, value] of Object.entries(raw)) {
    if (!isExtraKey(key) || typeof value !== "string") continue;
    try {
      JSON.parse(value);
    } catch {
      continue;
    }
    const entrySize = key.length + value.length;
    if (size + entrySize > MAX_EXTRAS_SIZE) break;
    extras[key] = value;
    size += entrySize;
  }
  return extras;
}

/**
 * Strictly validates an exported progress file. Unlike parseProgressState,
 * which silently repairs whatever localStorage holds, an import must refuse
 * anything it cannot account for: corrupt JSON, a missing version, an
 * unknown version, or maps that are not id-to-timestamp records.
 */
export function parseProgressExportFile(
  rawJson: string,
  options?: NormalizeProgressOptions
): ParseProgressExportResult {
  let parsed: unknown;
  try {
    parsed = JSON.parse(rawJson);
  } catch {
    return { ok: false, error: "That file is not valid JSON." };
  }

  if (!isRecord(parsed)) {
    return { ok: false, error: "That file does not contain a progress object." };
  }

  if (parsed.version === undefined) {
    return { ok: false, error: "That file has no progress version field." };
  }

  if (parsed.version !== CURRENT_PROGRESS_VERSION) {
    return {
      ok: false,
      error: `Unsupported progress file version: ${String(
        parsed.version
      )}. This site reads version ${CURRENT_PROGRESS_VERSION}.`,
    };
  }

  if (parsed.completed !== undefined && !isStringRecord(parsed.completed)) {
    return {
      ok: false,
      error: "The completed field is not an id-to-timestamp map.",
    };
  }

  if (
    parsed.legacyCompleted !== undefined &&
    !isStringRecord(parsed.legacyCompleted)
  ) {
    return {
      ok: false,
      error: "The legacyCompleted field is not an id-to-timestamp map.",
    };
  }

  if (parsed.reviews !== undefined) {
    if (
      !isRecord(parsed.reviews) ||
      parsed.reviews.version !== REVIEWS_VERSION ||
      !isRecord(parsed.reviews.cards) ||
      !Object.values(parsed.reviews.cards).every(isStoredCardReview)
    ) {
      return {
        ok: false,
        error:
          "The reviews field is not a version " +
          REVIEWS_VERSION +
          " card-review map.",
      };
    }
  }

  if (parsed.extras !== undefined) {
    if (!isRecord(parsed.extras)) {
      return { ok: false, error: "The extras field is not a key-to-string map." };
    }
    const rawSize = Object.entries(parsed.extras).reduce(
      (total, [key, value]) =>
        total + key.length + (typeof value === "string" ? value.length : 0),
      0
    );
    if (rawSize > MAX_EXTRAS_SIZE) {
      return { ok: false, error: "The extras field is larger than the 2 MB import limit." };
    }
    parsed.extras = normalizeExtras(parsed.extras);
  }

  return { ok: true, state: normalizeProgressState(parsed, options) };
}

/** Merges two states, keeping the later timestamp per id. */
export function mergeProgressStates(
  current: ProgressState,
  incoming: ProgressState
): ProgressState {
  const merged = emptyProgressState();
  for (const [id, timestamp] of Object.entries(current.completed)) {
    mergeTimestamp(merged.completed, id, timestamp);
  }
  for (const [id, timestamp] of Object.entries(incoming.completed)) {
    mergeTimestamp(merged.completed, id, timestamp);
  }
  for (const [id, timestamp] of Object.entries(current.legacyCompleted)) {
    mergeTimestamp(merged.legacyCompleted, id, timestamp);
  }
  for (const [id, timestamp] of Object.entries(incoming.legacyCompleted)) {
    mergeTimestamp(merged.legacyCompleted, id, timestamp);
  }
  if (current.reviews || incoming.reviews) {
    const cards: Record<string, StoredCardReview> = {};
    for (const source of [current.reviews, incoming.reviews]) {
      if (!source) continue;
      for (const [id, review] of Object.entries(source.cards)) {
        const existing = cards[id];
        if (
          !existing ||
          new Date(review.lastReviewedAt).getTime() >=
            new Date(existing.lastReviewedAt).getTime()
        ) {
          cards[id] = review;
        }
      }
    }
    merged.reviews = { version: REVIEWS_VERSION, cards };
  }
  const extras = { ...(incoming.extras ?? {}), ...(current.extras ?? {}) };
  if (Object.keys(extras).length > 0) merged.extras = extras;
  return merged;
}

/** Prefix of the downloaded backup file: `cs-prep-progress-YYYY-MM-DD.json`. */
export const PROGRESS_EXPORT_PREFIX = "cs-prep-progress";

/** Backup file name for an export, stamped with the UTC day so repeated
 *  downloads stay distinguishable in the learner's Downloads folder. */
export function progressExportFileName(date: Date = new Date()): string {
  return `${PROGRESS_EXPORT_PREFIX}-${date.toISOString().slice(0, 10)}.json`;
}

function sortedRecord(source: Record<string, string>): Record<string, string> {
  const out: Record<string, string> = {};
  for (const key of Object.keys(source).sort()) out[key] = source[key];
  return out;
}

/**
 * Canonical JSON for the export file. Ids are sorted so two exports of the
 * same progress are byte-identical, and the payload always carries `version`
 * so the strict importer accepts it back unchanged.
 */
export function serializeProgressExport(state: ProgressState): string {
  const payload: Record<string, unknown> = {
    version: CURRENT_PROGRESS_VERSION,
    completed: sortedRecord(state.completed),
    legacyCompleted: sortedRecord(state.legacyCompleted),
  };
  if (state.reviews) {
    const cards: Record<string, StoredCardReview> = {};
    for (const key of Object.keys(state.reviews.cards).sort()) {
      cards[key] = state.reviews.cards[key];
    }
    payload.reviews = { version: REVIEWS_VERSION, cards };
  }
  if (state.extras && Object.keys(state.extras).length > 0) {
    payload.extras = sortedRecord(state.extras);
  }
  return JSON.stringify(payload, null, 2);
}

/** The slice of the Web Storage API the tracker needs, so callers can inject a
 *  stub in tests and every access stays inside a try/catch. */
export interface ProgressStorage {
  getItem(key: string): string | null;
  setItem(key: string, value: string): void;
  readonly length?: number;
  key?(index: number): string | null;
  removeItem?(key: string): void;
}

function readStoredExtras(storage: ProgressStorage): Record<string, string> {
  if (typeof storage.key !== "function" || typeof storage.length !== "number") return {};
  const values: Record<string, string> = {};
  try {
    for (let index = 0; index < storage.length; index += 1) {
      const key = storage.key(index);
      if (!key || !isExtraKey(key)) continue;
      const value = storage.getItem(key);
      if (value !== null) values[key] = value;
    }
  } catch {
    return {};
  }
  return normalizeExtras(values);
}

/**
 * Reads stored progress. Never throws: a missing store (server render, blocked
 * third-party storage) or an unreadable value degrades to an empty state,
 * which downstream writes may still replace.
 */
export function readProgressFromStorage(
  storage: ProgressStorage | null | undefined,
  options?: NormalizeProgressOptions
): ProgressState {
  if (!storage) return emptyProgressState();
  try {
    const state = parseProgressState(storage.getItem(STORAGE_KEY), options);
    const extras = readStoredExtras(storage);
    if (Object.keys(extras).length > 0) state.extras = extras;
    return state;
  } catch {
    console.warn("sdp-progress: unreadable storage, starting from empty");
    return emptyProgressState();
  }
}

/**
 * Writes progress, reporting success instead of throwing. A failed write
 * (private mode, quota) leaves the caller's in-memory state intact, so the UI
 * keeps working for this session rather than losing it to an exception.
 */
export function writeProgressToStorage(
  storage: ProgressStorage | null | undefined,
  state: ProgressState
): boolean {
  if (!storage) return false;
  try {
    storage.setItem(STORAGE_KEY, JSON.stringify(state));
    return true;
  } catch {
    console.warn("sdp-progress: storage failure, unable to save");
    return false;
  }
}

export interface ProgressImportOptions extends NormalizeProgressOptions {
  storage: ProgressStorage;
}

/**
 * Imports an export file into storage. The payload is validated first and an
 * invalid file returns before any write, so a truncated or foreign JSON file
 * can never blank out the progress already in this browser.
 */
export function importProgressFile(
  rawJson: string,
  current: ProgressState,
  mode: "merge" | "replace",
  options: ProgressImportOptions
): ParseProgressExportResult {
  const { storage, ...normalizeOptions } = options;
  const parsed = parseProgressExportFile(rawJson, normalizeOptions);
  if (!parsed.ok) return parsed;

  const next =
    mode === "merge" ? mergeProgressStates(current, parsed.state) : parsed.state;
  const localExtras = readStoredExtras(storage);
  const importedExtras = parsed.state.extras ?? {};
  const extras = mode === "merge"
    ? { ...importedExtras, ...(current.extras ?? {}), ...localExtras }
    : importedExtras;
  if (mode === "replace" && storage.removeItem && typeof storage.key === "function") {
    try {
      const localKeys: string[] = [];
      for (let index = 0; index < (storage.length ?? 0); index += 1) {
        const key = storage.key(index);
        if (key && isExtraKey(key)) localKeys.push(key);
      }
      for (const key of localKeys) storage.removeItem(key);
    } catch {
      return { ok: false, error: "This browser refused to replace stored progress." };
    }
  }
  if (Object.keys(extras).length > 0) next.extras = extras;
  else delete next.extras;
  const normalized = normalizeProgressState(next, normalizeOptions);
  if (!writeProgressToStorage(storage, normalized)) {
    return {
      ok: false,
      error:
        "The file is valid but this browser refused to store the imported progress.",
    };
  }
  for (const [key, value] of Object.entries(extras)) {
    try {
      storage.setItem(key, value);
    } catch {
      return { ok: false, error: "The file is valid but this browser refused to store all progress." };
    }
  }
  return { ok: true, state: normalized };
}

if (process.env.NODE_ENV === "test") {
  // eslint-disable-next-line @typescript-eslint/ban-ts-comment
  // @ts-expect-error
  if (typeof import.meta.vitest !== "undefined") {
    // eslint-disable-next-line @typescript-eslint/ban-ts-comment
    // @ts-expect-error
    const { it, expect } = import.meta.vitest;
    it("migration test: loads the v0 shape and yields v1", () => {
      const v0Shape = { "lld-parking-lot": "2024-01-01T00:00:00.000Z" };
      const result = normalizeProgressState(v0Shape, { knownIds: ["lld-parking-lot"] });
      expect(result).toEqual({
        version: 1,
        completed: { "lld-parking-lot": "2024-01-01T00:00:00.000Z" },
        legacyCompleted: {}
      });
    });
  }
}
