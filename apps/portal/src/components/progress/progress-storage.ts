/**
 * Legacy copy of the progress schema, kept only for its existing test suite.
 * Production code reads and writes `sdp-progress` through
 * `src/lib/progress-schema.ts`, whose `ProgressState` also carries the spaced
 * repetition `reviews` map; saving through this module would drop it. Import
 * from the lib module instead of extending this one.
 */
export const STORAGE_KEY = "sdp-progress";
export const CURRENT_PROGRESS_VERSION = 1;

export const PROGRESS_ID_ALIASES: Record<string, string> = {
  "theory-system-design-fundamentals-ml-generalization": "genai-concept-ml-generalization",
};

export interface ProgressState {
  version: typeof CURRENT_PROGRESS_VERSION;
  completed: Record<string, string>;
  legacyCompleted: Record<string, string>;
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

function mergeTimestamp(
  target: Record<string, string>,
  id: string,
  timestamp: string
) {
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
  raw: unknown,
  options: NormalizeProgressOptions = {}
): ProgressState {
  const state = emptyProgressState();
  if (!isRecord(raw)) return state;

  const aliases = options.aliases ?? PROGRESS_ID_ALIASES;
  const knownIds = options.knownIds ? new Set(options.knownIds) : null;
  const normalizedOptions = { aliases, knownIds, preserveLegacy: false };

  if (isRecord(raw.completed)) {
    for (const [id, timestamp] of Object.entries(raw.completed)) {
      ingestCompleted(state, id, timestamp, normalizedOptions);
    }
  }

  if (isRecord(raw.legacyCompleted)) {
    for (const [id, timestamp] of Object.entries(raw.legacyCompleted)) {
      ingestCompleted(state, id, timestamp, {
        aliases,
        knownIds,
        preserveLegacy: true,
      });
    }
  }

  return state;
}

export function parseProgressState(
  raw: string | null,
  options?: NormalizeProgressOptions
): ProgressState {
  if (!raw) return emptyProgressState();
  return normalizeProgressState(JSON.parse(raw), options);
}
