import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

function transpileAndImport(relativeUrl, outName) {
  const outputRoot = fs.mkdtempSync(
    path.join(os.tmpdir(), "portal-scored-quizzes-test-")
  );
  const modulePath = fileURLToPath(new URL(relativeUrl, import.meta.url));
  const source = fs.readFileSync(modulePath, "utf-8");
  const transpiled = ts.transpileModule(source, {
    compilerOptions: {
      esModuleInterop: true,
      module: ts.ModuleKind.ES2022,
      target: ts.ScriptTarget.ES2022,
    },
  });
  // Stub the content loader so pure helpers can be imported in isolation
  fs.writeFileSync(
    path.join(outputRoot, "loader.mjs"),
    "export function loadFile() { return null; }\n"
  );
  const outFile = path.join(outputRoot, outName);
  fs.writeFileSync(
    outFile,
    transpiled.outputText.replace(/from ["']\.\/loader["']/g, 'from "./loader.mjs"')
  );
  return import(pathToFileURL(outFile).href);
}

const BANDS = [
  { scoreRange: "18-20", percentage: "90-100%", assessment: "Excellent", recommendation: "Great job!" },
  { scoreRange: "15-17", percentage: "75-89%", assessment: "Good", recommendation: "Review weak areas" },
  { scoreRange: "12-14", percentage: "60-74%", assessment: "Fair", recommendation: "More practice needed" },
  { scoreRange: "0-11", percentage: "0-59%", assessment: "Needs Work", recommendation: "Study fundamentals first" },
];

test("bandForScore maps scores onto the quiz scoring table", async () => {
  const { bandForScore } = await transpileAndImport(
    "../src/app/quizzes/quiz-results.ts",
    "quiz-results.mjs"
  );

  assert.equal(bandForScore(BANDS, 20, 20).assessment, "Excellent");
  assert.equal(bandForScore(BANDS, 16, 20).assessment, "Good"); // 80%
  assert.equal(bandForScore(BANDS, 13, 20).assessment, "Fair"); // 65%
  assert.equal(bandForScore(BANDS, 5, 20).assessment, "Needs Work"); // 25%
});

test("bandForScore falls back to the lowest band and handles edge input", async () => {
  const { bandForScore } = await transpileAndImport(
    "../src/app/quizzes/quiz-results.ts",
    "quiz-results.mjs"
  );

  const gapped = [
    { scoreRange: "x", percentage: "90-100%", assessment: "Top", recommendation: "" },
    { scoreRange: "y", percentage: "0-50%", assessment: "Bottom", recommendation: "" },
  ];
  assert.equal(bandForScore(gapped, 3, 4).assessment, "Bottom"); // 75% falls between ranges
  assert.equal(bandForScore([], 1, 1), null);
  assert.equal(bandForScore(BANDS, 0, 0), null);
});

test("getBestAttempt returns the highest-scoring attempt or null", async () => {
  const { getBestAttempt } = await transpileAndImport(
    "../src/app/quizzes/quiz-results.ts",
    "quiz-results.mjs"
  );

  assert.equal(getBestAttempt([]), null);
  const attempts = [
    { date: "2026-01-01", score: 12, total: 20 },
    { date: "2026-01-02", score: 17, total: 20 },
    { date: "2026-01-03", score: 15, total: 20 },
  ];
  assert.equal(getBestAttempt(attempts).score, 17);
});

test("loadQuizAttempts reads the runner's localStorage key and validates entries", async () => {
  const store = new Map();
  globalThis.window = {
    localStorage: {
      getItem: (k) => (store.has(k) ? store.get(k) : null),
      setItem: (k, v) => store.set(k, v),
    },
  };
  const { loadQuizAttempts, quizResultsKey } = await transpileAndImport(
    "../src/app/quizzes/quiz-results.ts",
    "quiz-results.mjs"
  );

  assert.equal(quizResultsKey("monotonic-stack"), "quiz-progress-monotonic-stack");
  assert.deepEqual(loadQuizAttempts("missing"), []);

  store.set("quiz-progress-monotonic-stack", JSON.stringify([
    { date: "2026-01-01", score: 12, total: 20, sections: {}, missed: [3] },
    { bogus: true },
  ]));
  const attempts = loadQuizAttempts("monotonic-stack");
  assert.equal(attempts.length, 1);
  assert.equal(attempts[0].score, 12);

  store.set("quiz-progress-bad", "not json");
  assert.deepEqual(loadQuizAttempts("bad"), []);

  delete globalThis.window;
});

test("quiz detail page shows the best-score badge above the viewer", async () => {
  const source = fs.readFileSync(
    fileURLToPath(new URL("../src/app/quizzes/[quiz]/page.tsx", import.meta.url)),
    "utf-8"
  );
  assert.match(source, /BestScoreBadge/);
  assert.match(source, /slug=\{params\.quiz\}/);
});

test("plain-reading markdown mode and the answer-key reveal are preserved", async () => {
  const source = fs.readFileSync(
    fileURLToPath(new URL("../src/components/interview/QuizViewer.tsx", import.meta.url)),
    "utf-8"
  );
  assert.match(source, /Markdown View/);
  assert.match(source, /RevealPanel/);
  assert.match(source, /QuizRunner/);
});
