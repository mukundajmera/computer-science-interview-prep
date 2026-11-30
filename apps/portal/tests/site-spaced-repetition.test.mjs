import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

async function importTsModule(rel) {
  const outputRoot = fs.mkdtempSync(
    path.join(os.tmpdir(), "portal-spaced-repetition-test-")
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

const sr = await importTsModule("../src/lib/spaced-repetition.ts");
const schema = await importTsModule("../src/lib/progress-schema.ts");

const T0 = new Date("2026-01-01T09:00:00.000Z");
const day = (n) => new Date(T0.getTime() + n * 24 * 60 * 60 * 1000);

test("a new card is due immediately", () => {
  const state = sr.newCardState(T0);
  assert.equal(state.easeFactor, 2.5);
  assert.equal(state.repetitions, 0);
  assert.equal(sr.isDue(state, T0), true);
});

test("good grades follow the 1 then 6 day ramp", () => {
  let state = sr.newCardState(T0);
  state = sr.scheduleReview(state, "good", T0);
  assert.equal(state.repetitions, 1);
  assert.equal(state.intervalDays, 1);
  assert.equal(state.dueAt, day(1).toISOString());
  state = sr.scheduleReview(state, "good", day(1));
  assert.equal(state.repetitions, 2);
  assert.equal(state.intervalDays, 6);
  assert.equal(state.dueAt, day(7).toISOString());
  state = sr.scheduleReview(state, "good", day(7));
  assert.equal(state.repetitions, 3);
  assert.ok(state.intervalDays > 6);
});

test("again resets repetitions and keeps the card due now", () => {
  let state = sr.scheduleReview(sr.newCardState(T0), "good", T0);
  state = sr.scheduleReview(state, "good", day(1));
  state = sr.scheduleReview(state, "again", day(7));
  assert.equal(state.repetitions, 0);
  assert.equal(state.intervalDays, 0);
  assert.equal(sr.isDue(state, day(7)), true);
});

test("easy grows the interval faster than good", () => {
  const base = sr.scheduleReview(sr.newCardState(T0), "good", T0);
  const good = sr.scheduleReview(base, "good", day(1));
  const easy = sr.scheduleReview(base, "easy", day(1));
  assert.ok(easy.intervalDays > good.intervalDays);
});

test("ease factor never drops below 1.3", () => {
  let state = sr.newCardState(T0);
  for (let i = 0; i < 10; i++) {
    state = sr.scheduleReview(state, "again", day(i));
  }
  assert.equal(state.easeFactor, 1.3);
});

test("dueCardIds counts never-reviewed cards as due", () => {
  const reviewed = sr.scheduleReview(sr.newCardState(T0), "easy", T0);
  const reviews = { b: reviewed };
  assert.deepEqual(sr.dueCardIds(reviews, ["a", "b"], T0), ["a"]);
  const later = day(reviewed.intervalDays + 1);
  assert.deepEqual(sr.dueCardIds(reviews, ["a", "b"], later), ["a", "b"]);
});

test("schema keeps v1 states without reviews byte-identical", () => {
  const original = {
    version: 1,
    completed: { "lld-parking-lot": "2026-01-01T00:00:00.000Z" },
    legacyCompleted: {},
  };
  const parsed = schema.parseProgressExportFile(JSON.stringify(original));
  assert.equal(parsed.ok, true);
  assert.deepEqual(parsed.state, original);
});

test("schema preserves a well-formed reviews map", () => {
  const review = sr.scheduleReview(sr.newCardState(T0), "good", T0);
  const original = {
    version: 1,
    completed: {},
    legacyCompleted: {},
    reviews: { version: 1, cards: { "flashcard:d1:c1": review } },
  };
  const parsed = schema.parseProgressExportFile(JSON.stringify(original));
  assert.equal(parsed.ok, true);
  assert.deepEqual(parsed.state, original);
});

test("strict import refuses a malformed reviews map", () => {
  const parsed = schema.parseProgressExportFile(
    JSON.stringify({
      version: 1,
      completed: {},
      reviews: { version: 1, cards: { c1: { easeFactor: "high" } } },
    })
  );
  assert.equal(parsed.ok, false);
  assert.match(parsed.error, /reviews/);
});

test("merge keeps the later review per card", () => {
  const older = sr.scheduleReview(sr.newCardState(T0), "good", T0);
  const newer = sr.scheduleReview(older, "again", day(2));
  const current = {
    version: 1,
    completed: {},
    legacyCompleted: {},
    reviews: { version: 1, cards: { "flashcard:d1:c1": older } },
  };
  const incoming = {
    version: 1,
    completed: {},
    legacyCompleted: {},
    reviews: { version: 1, cards: { "flashcard:d1:c1": newer } },
  };
  const merged = schema.mergeProgressStates(current, incoming);
  assert.equal(merged.reviews.cards["flashcard:d1:c1"].lastReviewedAt, newer.lastReviewedAt);
  assert.equal(merged.reviews.cards["flashcard:d1:c1"].repetitions, 0);
});
