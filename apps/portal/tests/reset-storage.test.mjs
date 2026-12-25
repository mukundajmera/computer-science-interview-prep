import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const tempDir = fs.mkdtempSync(path.join(os.tmpdir(), "portal-reset-storage-test-"));
test.after(() => fs.rmSync(tempDir, { recursive: true, force: true }));

function compileModule(relPath, replacements = []) {
  const source = fs.readFileSync(path.join(portalRoot, relPath), "utf-8");
  let output = ts.transpileModule(source, {
    compilerOptions: {
      esModuleInterop: true,
      module: ts.ModuleKind.ES2022,
      target: ts.ScriptTarget.ES2022,
    },
  }).outputText;
  for (const [pattern, replacement] of replacements) {
    output = output.replace(pattern, replacement);
  }
  return output;
}

fs.writeFileSync(
  path.join(tempDir, "progress-schema.mjs"),
  compileModule("src/lib/progress-schema.ts")
);
fs.writeFileSync(
  path.join(tempDir, "reset-storage.mjs"),
  compileModule("src/components/progress/reset-storage.ts", [
    [/from ["']@\/lib\/progress-schema["']/g, 'from "./progress-schema.mjs"'],
  ])
);

const {
  browserStorage,
  resetAll,
  resetDeck,
  resetQuiz,
  resetPath,
  resetTaskList,
} = await import(pathToFileURL(path.join(tempDir, "reset-storage.mjs")).href);

function createFakeStorage(initial = {}, options = {}) {
  const store = new Map(
    Object.entries(initial).map(([key, value]) => [key, String(value)])
  );
  return {
    get length() {
      if (options.throwOnLength) throw new Error("length blocked");
      return store.size;
    },
    key(index) {
      if (options.throwOnKey) throw new Error("key blocked");
      const keys = Array.from(store.keys());
      return index >= 0 && index < keys.length ? keys[index] : null;
    },
    getItem(key) {
      if (options.throwOnGet) throw new Error("getItem blocked");
      return store.has(key) ? store.get(key) : null;
    },
    setItem(key, value) {
      if (options.throwOnSet) throw new Error("setItem blocked");
      store.set(key, String(value));
    },
    removeItem(key) {
      if (options.throwOnRemove) throw new Error("removeItem blocked");
      store.delete(key);
    },
    clear() {
      store.clear();
    },
  };
}

function keysOf(storage) {
  const keys = [];
  for (let i = 0; i < storage.length; i++) {
    const key = storage.key(i);
    if (key !== null) keys.push(key);
  }
  return keys.sort();
}

const readSource = (relPath) =>
  fs.readFileSync(path.join(portalRoot, relPath), "utf-8");

test("resetAll removes every progress key family while keeping sdp-theme and unrelated keys", () => {
  const storage = createFakeStorage({
    "sdp-progress": JSON.stringify({
      version: 1,
      completed: { "theory-cap": "2026-01-01T00:00:00.000Z" },
      legacyCompleted: {},
      reviews: {
        version: 1,
        cards: {
          "flashcard:hld-core:1": {
            easeFactor: 2.5,
            intervalDays: 1,
            repetitions: 1,
            dueAt: "2026-01-02T00:00:00.000Z",
            lastReviewedAt: "2026-01-01T00:00:00.000Z",
          },
        },
      },
    }),
    "flashcard-progress-hld-core": JSON.stringify({ "hld-core-1": "Good" }),
    "quiz-progress-distributed-systems-core": JSON.stringify([
      { date: "2026-01-01T00:00:00.000Z", score: 18, total: 20 },
    ]),
    learning_path_progress_junior: JSON.stringify({ "jun-th-big-o": true }),
    "tasklist-/resources/study-plans/12-week-plan": JSON.stringify({ "0:abc": true }),
    "sdp-theme": "dark",
    "unrelated-preference": "keep-me",
  });

  resetAll(storage);

  assert.deepEqual(keysOf(storage), ["sdp-theme", "unrelated-preference"]);
  assert.equal(storage.getItem("sdp-theme"), "dark");
  assert.equal(storage.getItem("unrelated-preference"), "keep-me");
  assert.equal(storage.getItem("sdp-progress"), null);
  assert.equal(storage.getItem("flashcard-progress-hld-core"), null);
  assert.equal(storage.getItem("quiz-progress-distributed-systems-core"), null);
  assert.equal(storage.getItem("learning_path_progress_junior"), null);
  assert.equal(storage.getItem("tasklist-/resources/study-plans/12-week-plan"), null);
});

test("resetAll removes multiple keys across each progress family", () => {
  const storage = createFakeStorage({
    "sdp-progress": "{}",
    "flashcard-progress-deck-a": "{}",
    "flashcard-progress-deck-b": "{}",
    "quiz-progress-quiz-a": "[]",
    "quiz-progress-quiz-b": "[]",
    learning_path_progress_junior: "{}",
    learning_path_progress_senior: "{}",
    "tasklist-/resources/a": "{}",
    "tasklist-/resources/b": "{}",
    "sdp-theme": "light",
  });

  resetAll(storage);

  assert.deepEqual(keysOf(storage), ["sdp-theme"]);
});

test("resetDeck removes deck progress and only that deck's SM-2 review entries", () => {
  const storage = createFakeStorage({
    "flashcard-progress-lld": JSON.stringify({ "lld-1": "Easy" }),
    "flashcard-progress-lld-patterns": JSON.stringify({ "lld-patterns-1": "Hard" }),
    "sdp-progress": JSON.stringify({
      version: 1,
      completed: { "theory-cap": "2026-01-01T00:00:00.000Z" },
      legacyCompleted: { "old-id": "2025-12-01T00:00:00.000Z" },
      reviews: {
        version: 1,
        cards: {
          "flashcard:lld:lld-1": { easeFactor: 2.6, intervalDays: 4 },
          "flashcard:lld:lld-2": { easeFactor: 2.5, intervalDays: 1 },
          "flashcard:lld-patterns:lld-patterns-1": { easeFactor: 2.3, intervalDays: 1 },
        },
      },
    }),
  });

  resetDeck(storage, "lld");

  assert.equal(storage.getItem("flashcard-progress-lld"), null);
  assert.equal(
    storage.getItem("flashcard-progress-lld-patterns"),
    JSON.stringify({ "lld-patterns-1": "Hard" })
  );

  const updated = JSON.parse(storage.getItem("sdp-progress"));
  assert.deepEqual(updated.completed, { "theory-cap": "2026-01-01T00:00:00.000Z" });
  assert.deepEqual(updated.legacyCompleted, { "old-id": "2025-12-01T00:00:00.000Z" });
  assert.deepEqual(Object.keys(updated.reviews.cards), [
    "flashcard:lld-patterns:lld-patterns-1",
  ]);
});

test("resetDeck leaves missing or review-free sdp-progress untouched and tolerates corrupt JSON", () => {
  const withoutProgress = createFakeStorage({
    "flashcard-progress-d1": JSON.stringify({ c1: "Good" }),
  });
  resetDeck(withoutProgress, "d1");
  assert.deepEqual(keysOf(withoutProgress), []);

  const rawWithoutReviews = JSON.stringify({
    version: 1,
    completed: { "theory-a": "2026-01-01T00:00:00.000Z" },
    legacyCompleted: {},
  });
  const noReviews = createFakeStorage({
    "flashcard-progress-d1": "{}",
    "sdp-progress": rawWithoutReviews,
  });
  resetDeck(noReviews, "d1");
  assert.equal(noReviews.getItem("sdp-progress"), rawWithoutReviews);

  const corrupt = createFakeStorage({
    "flashcard-progress-d1": "{}",
    "sdp-progress": "{broken",
  });
  assert.doesNotThrow(() => resetDeck(corrupt, "d1"));
  assert.equal(corrupt.getItem("flashcard-progress-d1"), null);
});

test("resetQuiz and resetPath remove only the targeted key", () => {
  const storage = createFakeStorage({
    "quiz-progress-greedy": "[]",
    "quiz-progress-trie": "[1]",
    learning_path_progress_junior: '{"a":true}',
    learning_path_progress_staff: '{"b":true}',
    "sdp-progress": '{"version":1,"completed":{},"legacyCompleted":{}}',
    "sdp-theme": "system",
  });

  resetQuiz(storage, "greedy");
  assert.equal(storage.getItem("quiz-progress-greedy"), null);
  assert.equal(storage.getItem("quiz-progress-trie"), "[1]");

  resetPath(storage, "junior");
  assert.equal(storage.getItem("learning_path_progress_junior"), null);
  assert.equal(storage.getItem("learning_path_progress_staff"), '{"b":true}');
  assert.equal(storage.getItem("sdp-theme"), "system");
  assert.ok(storage.getItem("sdp-progress"));
});

test("resetTaskList removes only the targeted checklist key", () => {
  const storage = createFakeStorage({
    "tasklist-/resources/study-plans/12-week-plan": '{"0:abc":true}',
    "tasklist-/resources/checklists/system-design": '{"0:def":true}',
    "sdp-theme": "system",
  });

  resetTaskList(storage, "/resources/study-plans/12-week-plan");
  assert.equal(storage.getItem("tasklist-/resources/study-plans/12-week-plan"), null);
  assert.equal(storage.getItem("tasklist-/resources/checklists/system-design"), '{"0:def":true}');
  assert.equal(storage.getItem("sdp-theme"), "system");
});

test("reset helpers handle null, undefined, and hostile storage without throwing", () => {
  for (const target of [null, undefined]) {
    assert.doesNotThrow(() => resetAll(target));
    assert.doesNotThrow(() => resetDeck(target, "d1"));
    assert.doesNotThrow(() => resetQuiz(target, "q1"));
    assert.doesNotThrow(() => resetPath(target, "p1"));
    assert.doesNotThrow(() => resetTaskList(target, "/resources/a"));
  }

  const throwing = createFakeStorage(
    {
      "sdp-progress": "{}",
      "flashcard-progress-d1": "{}",
      "quiz-progress-q1": "[]",
      learning_path_progress_p1: "{}",
      "tasklist-/resources/a": "{}",
    },
    {
      throwOnLength: true,
      throwOnKey: true,
      throwOnGet: true,
      throwOnSet: true,
      throwOnRemove: true,
    }
  );

  assert.doesNotThrow(() => resetAll(throwing));
  assert.doesNotThrow(() => resetDeck(throwing, "d1"));
  assert.doesNotThrow(() => resetQuiz(throwing, "q1"));
  assert.doesNotThrow(() => resetPath(throwing, "p1"));
  assert.doesNotThrow(() => resetTaskList(throwing, "/resources/a"));
});

test("browserStorage guards missing and blocked window.localStorage", () => {
  const prevWindow = globalThis.window;
  try {
    delete globalThis.window;
    assert.equal(browserStorage(), null);

    globalThis.window = {
      get localStorage() {
        throw new Error("SecurityError");
      },
    };
    assert.equal(browserStorage(), null);

    const fake = createFakeStorage();
    globalThis.window = { localStorage: fake };
    assert.equal(browserStorage(), fake);
  } finally {
    if (prevWindow === undefined) {
      delete globalThis.window;
    } else {
      globalThis.window = prevWindow;
    }
  }
});

test("UI components expose reset actions with confirmations and in-memory resets", () => {
  const dashboard = readSource("src/components/progress/ProgressDashboard.tsx");
  assert.match(dashboard, /Reset all progress/);
  assert.match(dashboard, /window\.confirm/);
  assert.match(dashboard, /cannot be undone/i);
  assert.match(dashboard, /Export JSON/);
  assert.match(dashboard, /resetAll\(/);
  assert.match(dashboard, /sdp-progress-changed/);

  const viewer = readSource("src/app/flashcards/[deck]/FlashcardViewer.tsx");
  assert.match(viewer, /Reset this deck/);
  assert.match(viewer, /window\.confirm/);
  assert.match(viewer, /resetDeck\(/);

  const runner = readSource("src/components/quiz/QuizRunner.tsx");
  assert.match(runner, /attempts\.length > 0/);
  assert.match(runner, /Clear attempts/);
  assert.match(runner, /window\.confirm/);
  assert.match(runner, /resetQuiz\(/);

  const pathCard = readSource("src/components/learning-paths/LearningPathCard.tsx");
  assert.match(pathCard, /Reset path/);
  assert.match(pathCard, /window\.confirm/);
  assert.match(pathCard, /resetPath\(/);
  assert.match(pathCard, /setCompletedItems\(\{\}\)/);

  const taskList = readSource("src/components/content/TaskListProgress.tsx");
  assert.match(taskList, /Reset this checklist/);
  assert.match(taskList, /resetTaskList\(/);
  assert.match(taskList, /aria-label/);
});
