import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

async function importTsModule(rel) {
  const outputRoot = fs.mkdtempSync(
    path.join(os.tmpdir(), "portal-progress-export-test-")
  );
  const modulePath = fileURLToPath(new URL(rel, import.meta.url));
  const source = fs.readFileSync(modulePath, "utf-8");
  const transpiled = ts.transpileModule(source, {
    compilerOptions: {
      esModuleInterop: true,
      module: ts.ModuleKind.ES2022,
      target: ts.ScriptTarget.ES2022,
    },
  });
  const outFile = path.join(
    outputRoot,
    path.basename(rel).replace(/\.ts$/, ".mjs")
  );
  fs.writeFileSync(outFile, transpiled.outputText);
  return import(pathToFileURL(outFile).href);
}

function readSource(relativePath) {
  return fs.readFileSync(
    fileURLToPath(new URL(relativePath, import.meta.url)),
    "utf-8"
  );
}

const schema = await importTsModule("../src/lib/progress-schema.ts");
const {
  STORAGE_KEY,
  emptyProgressState,
  importProgressFile,
  parseProgressExportFile,
  progressExportFileName,
  readProgressFromStorage,
  serializeProgressExport,
  writeProgressToStorage,
} = schema;

/** Recording stand-in for `localStorage`; throws when asked to be hostile. */
function fakeStorage(initial = {}, options = {}) {
  const values = { ...initial };
  const reads = [];
  const writes = [];
  return {
    reads,
    writes,
    getItem(key) {
      reads.push(key);
      if (options.throwOnRead) throw new Error("read blocked");
      return key in values ? values[key] : null;
    },
    setItem(key, value) {
      writes.push({ key, value });
      if (options.throwOnWrite) throw new Error("quota exceeded");
      values[key] = value;
    },
    get length() {
      return Object.keys(values).length;
    },
    key(index) {
      return Object.keys(values)[index] ?? null;
    },
    removeItem(key) {
      delete values[key];
    },
    values,
  };
}

const CARD = {
  easeFactor: 2.5,
  intervalDays: 4,
  repetitions: 2,
  dueAt: "2026-12-20T00:00:00.000Z",
  lastReviewedAt: "2026-12-16T00:00:00.000Z",
};

const SAMPLE = {
  version: 1,
  completed: {
    "zeta-last": "2026-02-01T00:00:00.000Z",
    "lld-parking-lot": "2026-01-01T00:00:00.000Z",
  },
  legacyCompleted: {
    "retired-topic": "2026-03-01T00:00:00.000Z",
  },
  reviews: { version: 1, cards: { "flashcard:core:2": CARD } },
};

// --- export naming / payload -------------------------------------------------

test("export file name follows cs-prep-progress-YYYY-MM-DD.json", () => {
  assert.equal(
    progressExportFileName(new Date("2026-12-03T09:00:00.000Z")),
    "cs-prep-progress-2026-12-03.json"
  );
});

test("export file name uses the UTC day at both end-of-day boundaries", () => {
  assert.equal(
    progressExportFileName(new Date("2026-12-31T23:59:59.999Z")),
    "cs-prep-progress-2026-12-31.json"
  );
  assert.equal(
    progressExportFileName(new Date("2027-01-01T00:00:00.000Z")),
    "cs-prep-progress-2027-01-01.json"
  );
});

test("export file name defaults to today", () => {
  assert.equal(
    progressExportFileName(),
    `cs-prep-progress-${new Date().toISOString().slice(0, 10)}.json`
  );
});

test("export payload is a versioned schema file with sorted ids", () => {
  const payload = JSON.parse(serializeProgressExport(SAMPLE));

  assert.equal(payload.version, 1);
  assert.deepEqual(Object.keys(payload.completed), [
    "lld-parking-lot",
    "zeta-last",
  ]);
  assert.deepEqual(Object.keys(payload.legacyCompleted), ["retired-topic"]);
  assert.deepEqual(Object.keys(payload.reviews.cards), ["flashcard:core:2"]);
});

test("exported file re-imports to an identical state", () => {
  const parsed = parseProgressExportFile(serializeProgressExport(SAMPLE));

  assert.equal(parsed.ok, true);
  assert.deepEqual(parsed.state, SAMPLE);
});

test("empty progress exports, re-imports and stays empty", () => {
  const blank = emptyProgressState();
  const parsed = parseProgressExportFile(serializeProgressExport(blank));

  assert.equal(parsed.ok, true);
  assert.deepEqual(parsed.state, blank);
});

test("serialization is stable across an export/import/export cycle", () => {
  const first = serializeProgressExport(SAMPLE);
  const parsed = parseProgressExportFile(first);
  assert.equal(parsed.ok, true);
  assert.equal(serializeProgressExport(parsed.state), first);
});

test("export, clear, and import restores progress and prefixed raw storage values", () => {
  const initial = fakeStorage({
    [STORAGE_KEY]: JSON.stringify(SAMPLE),
    "flashcard-progress-x": JSON.stringify({ percent: 75 }),
    "quiz-progress-y": JSON.stringify({ score: 8 }),
    "learning_path_progress_z": JSON.stringify(["a", "b"]),
    "tasklist-/resources/study-plans/test": JSON.stringify({ "0:abc": true }),
  });
  const exported = serializeProgressExport(readProgressFromStorage(initial));
  for (const key of Object.keys(initial.values)) initial.removeItem(key);

  const result = importProgressFile(exported, emptyProgressState(), "replace", {
    storage: initial,
  });

  assert.equal(result.ok, true);
  assert.equal(initial.values["flashcard-progress-x"], JSON.stringify({ percent: 75 }));
  assert.equal(initial.values["quiz-progress-y"], JSON.stringify({ score: 8 }));
  assert.equal(initial.values["learning_path_progress_z"], JSON.stringify(["a", "b"]));
  assert.equal(initial.values["tasklist-/resources/study-plans/test"], JSON.stringify({ "0:abc": true }));
  assert.deepEqual(readProgressFromStorage(initial), JSON.parse(initial.values[STORAGE_KEY]));
});

test("v1 without extras stays importable and unapproved extras are ignored", () => {
  const plain = parseProgressExportFile(JSON.stringify({ version: 1, completed: {}, legacyCompleted: {} }));
  assert.equal(plain.ok, true);
  assert.deepEqual(plain.state.extras, undefined);

  const filtered = parseProgressExportFile(JSON.stringify({
    version: 1,
    completed: {},
    legacyCompleted: {},
    extras: {
      "flashcard-progress-good": "{\"ok\":true}",
      "sdp-theme": "dark",
      evil: "{\"x\":1}",
      "quiz-progress-bad": "not json",
    },
  }));
  assert.equal(filtered.ok, true);
  assert.deepEqual(filtered.state.extras, { "flashcard-progress-good": "{\"ok\":true}" });
});

// --- import validation: nothing reaches storage ------------------------------

const REJECTED = [
  ["empty file", ""],
  ["whitespace-only file", "   \n "],
  ["missing version", JSON.stringify({ completed: { a: "2026-01-01T00:00:00.000Z" } })],
  ["wrong version", JSON.stringify({ version: 99, completed: {} })],
  ["string version", JSON.stringify({ version: "1", completed: {} })],
  ["completed values not strings", JSON.stringify({ version: 1, completed: { a: 123 } })],
  ["array payload", JSON.stringify([1, 2, 3])],
  ["null payload", "null"],
  ["legacyCompleted of wrong type", JSON.stringify({ version: 1, legacyCompleted: ["a"] })],
  ["reviews without a version", JSON.stringify({ version: 1, reviews: { cards: {} } })],
  [
    "reviews with a malformed card",
    JSON.stringify({
      version: 1,
      reviews: { version: 1, cards: { "flashcard:a:b": { easeFactor: "high" } } },
    }),
  ],
];

const STORED_JSON = JSON.stringify({
  version: 1,
  completed: { "lld-parking-lot": "2026-01-01T00:00:00.000Z" },
  legacyCompleted: {},
});

for (const [label, raw] of REJECTED) {
  test(`${label} is refused without touching storage`, () => {
    const storage = fakeStorage({ [STORAGE_KEY]: STORED_JSON });
    const current = readProgressFromStorage(storage);

    for (const mode of ["merge", "replace"]) {
      const result = importProgressFile(raw, current, mode, { storage });

      assert.equal(result.ok, false, `${mode} mode accepted ${label}`);
      assert.equal(typeof result.error, "string");
      assert.ok(result.error.length > 0);
    }
    assert.deepEqual(storage.writes, []);
    assert.equal(
      storage.values[STORAGE_KEY],
      STORED_JSON,
      `stored progress changed while rejecting ${label}`
    );
  });
}

// --- import happy paths ------------------------------------------------------

test("replace import writes the file state once, dropping current-only ids", () => {
  const storage = fakeStorage();
  const current = {
    version: 1,
    completed: { "only-local": "2026-01-01T00:00:00.000Z" },
    legacyCompleted: {},
  };

  const result = importProgressFile(serializeProgressExport(SAMPLE), current, "replace", {
    storage,
    knownIds: ["lld-parking-lot", "zeta-last"],
  });

  assert.equal(result.ok, true);
  assert.deepEqual(Object.keys(result.state.completed).sort(), [
    "lld-parking-lot",
    "zeta-last",
  ]);
  assert.equal(result.state.completed["only-local"], undefined);
  assert.equal(storage.writes.length, 1);
  assert.equal(storage.writes[0].key, STORAGE_KEY);
  assert.deepEqual(JSON.parse(storage.values[STORAGE_KEY]), result.state);
});

test("merge import keeps the newer timestamp per id and unions both sides", () => {
  const storage = fakeStorage();
  const current = {
    version: 1,
    completed: {
      "lld-parking-lot": "2026-06-01T00:00:00.000Z",
      "only-local": "2026-05-01T00:00:00.000Z",
    },
    legacyCompleted: {},
  };

  const result = importProgressFile(serializeProgressExport(SAMPLE), current, "merge", {
    storage,
    knownIds: ["lld-parking-lot", "zeta-last", "only-local"],
  });

  assert.equal(result.ok, true);
  assert.deepEqual(result.state.completed, {
    "lld-parking-lot": "2026-06-01T00:00:00.000Z",
    "only-local": "2026-05-01T00:00:00.000Z",
    "zeta-last": "2026-02-01T00:00:00.000Z",
  });
  assert.equal(storage.writes.length, 1);
});

test("merge import keeps reviews from both sides", () => {
  const storage = fakeStorage();
  const current = {
    ...emptyProgressState(),
    reviews: {
      version: 1,
      cards: { "flashcard:core:1": { ...CARD, lastReviewedAt: "2026-12-01T00:00:00.000Z" } },
    },
  };

  const result = importProgressFile(serializeProgressExport(SAMPLE), current, "merge", {
    storage,
  });

  assert.equal(result.ok, true);
  assert.deepEqual(Object.keys(result.state.reviews.cards).sort(), [
    "flashcard:core:1",
    "flashcard:core:2",
  ]);
});

test("import routes ids the registry no longer knows into legacy progress", () => {
  const storage = fakeStorage();
  const result = importProgressFile(
    JSON.stringify({
      version: 1,
      completed: {
        "lld-parking-lot": "2026-01-01T00:00:00.000Z",
        "topic-deleted-last-year": "2026-01-02T00:00:00.000Z",
      },
      legacyCompleted: {},
    }),
    emptyProgressState(),
    "replace",
    { storage, knownIds: ["lld-parking-lot"] }
  );

  assert.equal(result.ok, true);
  assert.deepEqual(result.state.completed, {
    "lld-parking-lot": "2026-01-01T00:00:00.000Z",
  });
  assert.deepEqual(result.state.legacyCompleted, {
    "topic-deleted-last-year": "2026-01-02T00:00:00.000Z",
  });
});

// --- every storage access survives a hostile store --------------------------

test("reading a throwing storage degrades to an empty state", () => {
  const storage = fakeStorage({}, { throwOnRead: true });

  assert.deepEqual(readProgressFromStorage(storage), emptyProgressState());
});

test("writing to a throwing storage reports failure instead of throwing", () => {
  const storage = fakeStorage({}, { throwOnWrite: true });

  assert.equal(writeProgressToStorage(storage, emptyProgressState()), false);
});

test("an absent storage yields an empty state and a refused write", () => {
  assert.deepEqual(readProgressFromStorage(null), emptyProgressState());
  assert.equal(writeProgressToStorage(undefined, emptyProgressState()), false);
});

test("a valid file against a blocked store is reported as failed, not written", () => {
  const storage = fakeStorage({}, { throwOnWrite: true });
  const result = importProgressFile(serializeProgressExport(SAMPLE), emptyProgressState(), "replace", {
    storage,
  });

  assert.equal(result.ok, false);
  assert.match(result.error, /refused to store/);
});

test("reading a corrupt stored value yields an empty state", () => {
  const storage = fakeStorage({ [STORAGE_KEY]: "{not json" });

  assert.deepEqual(readProgressFromStorage(storage), emptyProgressState());
});

// --- component contracts ----------------------------------------------------

test("the dashboard exports the dated file through the shared payload builder", () => {
  const source = readSource("../src/components/progress/ProgressDashboard.tsx");

  assert.match(source, /progressExportFileName\(\)/);
  assert.match(source, /serializeProgressExport\(progress\)/);
  assert.doesNotMatch(source, /sdp-progress\.json/);
});

test("the dashboard download and import handlers stay guarded", () => {
  const source = readSource("../src/components/progress/ProgressDashboard.tsx");

  assert.match(source, /const handleExport = \(\) => \{\s*let fileName = "";\s*try \{/);
  assert.match(source, /reader\.onerror/);
  assert.match(source, /validateProgressFile\(content\)/);
});

test("progress reads and writes go through the guarded storage helpers", () => {
  const source = readSource("../src/components/progress/use-progress.ts");

  assert.match(source, /readProgressFromStorage\(currentStorage\(\)/);
  assert.match(source, /writeProgressToStorage\(currentStorage\(\)/);
  assert.match(source, /importProgressFile\(rawJson, progress, mode/);
  assert.doesNotMatch(source, /localStorage\.setItem/);
  assert.match(source, /return window\.localStorage;\s*\} catch \{/);
});

test("section cards report percent complete from the registry ids", () => {
  const card = readSource("../src/components/content/SectionCard.tsx");
  const badge = readSource("../src/components/progress/SectionProgressBadge.tsx");
  const home = readSource("../src/app/page.tsx");

  assert.match(card, /progressItemIds && progressItemIds\.length > 0/);
  assert.match(card, /<SectionProgressBadge itemIds=\{progressItemIds\} \/>/);
  assert.match(badge, /Math\.round\(\(completed \/ itemIds\.length\) \* 100\)/);
  assert.match(badge, /\{pct\}% done/);
  assert.match(home, /progressItemIds=\{sectionItemIds\[section\.label\]\}/);
});
