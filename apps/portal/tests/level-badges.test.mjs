import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");

function readSource(relativePath) {
  return fs.readFileSync(path.join(portalRoot, relativePath), "utf-8");
}

async function importQuizzesForDifficultyTest() {
  const outputRoot = fs.mkdtempSync(path.join(os.tmpdir(), "portal-level-badges-quiz-"));

  fs.writeFileSync(
    path.join(outputRoot, "loader.mjs"),
    `export function listMarkdownFiles() {
      return [
        "easy-quiz.md",
        "three-star-quiz.md",
        "hard-quiz.md",
        "medium-hard-quiz.md",
        "plain-quiz.md",
      ];
    }
    export function fileExists() {
      return false;
    }
    export function loadFile(relativePath) {
      const files = {
        "quizzes/easy-quiz.md": "# Easy\\n\\n> ⭐ Difficulty\\n---\\n### Question 1",
        "quizzes/three-star-quiz.md": "# Mid\\n\\n> ⭐⭐⭐ Difficulty\\n---\\n### Question 1 ⭐⭐⭐⭐",
        "quizzes/hard-quiz.md": "# Hard\\n\\nDifficulty: Hard\\n---\\n### Question 1",
        "quizzes/medium-hard-quiz.md": "# MH\\n\\nDifficulty: Medium-Hard\\n---\\n### Question 1",
        "quizzes/plain-quiz.md": "# Plain\\n\\n### Question 1 ⭐",
      };
      return files[relativePath] ?? null;
    }\n`
  );
  fs.writeFileSync(path.join(outputRoot, "prereq-order.mjs"), `export const QUIZ_ORDER = [];\n`);
  fs.writeFileSync(
    path.join(outputRoot, "source-provenance.mjs"),
    `export function isBlockedBySourceProvenance() { return false; }\n`
  );
  fs.writeFileSync(
    path.join(outputRoot, "utils.mjs"),
    ts.transpileModule(readSource("src/lib/slug-title.ts"), {
      compilerOptions: { module: ts.ModuleKind.ES2022, target: ts.ScriptTarget.ES2022 },
    }).outputText
  );

  const transpiled = ts.transpileModule(readSource("src/content/quizzes.ts"), {
    compilerOptions: {
      esModuleInterop: true,
      module: ts.ModuleKind.ES2022,
      target: ts.ScriptTarget.ES2022,
    },
  });
  const outputSource = transpiled.outputText
    .replace(/from ["']@\/content\/loader["']/g, 'from "./loader.mjs"')
    .replace(/from ["']@\/content\/prereq-order["']/g, 'from "./prereq-order.mjs"')
    .replace(/from ["']@\/content\/source-provenance["']/g, 'from "./source-provenance.mjs"')
    .replace(/from ["']@\/lib\/utils["']/g, 'from "./utils.mjs"');
  const outputPath = path.join(outputRoot, "quizzes.mjs");
  fs.writeFileSync(outputPath, outputSource);
  return import(pathToFileURL(outputPath).href);
}

test("flashcard deck pages render DifficultyBadge from deckData.difficulty", () => {
  const source = readSource("src/app/flashcards/[deck]/page.tsx");
  assert.match(source, /import \{ DifficultyBadge \} from "@\/components\/content\/DifficultyBadge"/);
  assert.match(source, /<DifficultyBadge difficulty=\{deckData\.difficulty\} \/>/);
});

test("interview session pages pass problem.difficulty to InterviewStepper, which renders DifficultyBadge", () => {
  const pageSource = readSource("src/app/interview/[type]/[project]/page.tsx");
  assert.match(pageSource, /difficulty=\{problem\.difficulty\}/);

  const stepperSource = readSource("src/components/interview/InterviewStepper.tsx");
  assert.match(stepperSource, /import \{ DifficultyBadge \} from "@\/components\/content\/DifficultyBadge"/);
  assert.match(stepperSource, /<DifficultyBadge difficulty=\{difficulty\} \/>/);
});

test("quiz pages render DifficultyBadge and quizzes index passes QuizEntry with difficulty to ContentList", () => {
  const detailSource = readSource("src/app/quizzes/[quiz]/page.tsx");
  assert.match(detailSource, /import \{ DifficultyBadge \} from "@\/components\/content\/DifficultyBadge"/);
  assert.match(detailSource, /<DifficultyBadge difficulty=\{quiz\.difficulty \?\? "intermediate"\} \/>/);

  const indexSource = readSource("src/app/quizzes/page.tsx");
  assert.match(indexSource, /<ContentList[\s\S]*items=\{quizzes\}/);

  const listSource = readSource("src/components/content/ContentList.tsx");
  assert.match(listSource, /<DifficultyBadge difficulty=\{item\.difficulty\} \/>/);
});

test("reveal quiz-answer and solution pages render DifficultyBadge", () => {
  const quizAnswerSource = readSource("src/app/reveal/quiz-answer/[quiz]/page.tsx");
  assert.match(quizAnswerSource, /import \{ DifficultyBadge \} from "@\/components\/content\/DifficultyBadge"/);
  assert.match(quizAnswerSource, /<DifficultyBadge difficulty=\{quiz\.difficulty\} \/>/);

  const solutionSource = readSource("src/app/reveal/solution/[type]/[slug]/page.tsx");
  assert.match(solutionSource, /import \{ DifficultyBadge \} from "@\/components\/content\/DifficultyBadge"/);
  assert.match(solutionSource, /<DifficultyBadge difficulty=\{problem\.difficulty\} \/>/);
});

test("resource detail pages render DifficultyBadge only when entry.difficulty is set", () => {
  const detailSource = readSource("src/app/resources/[category]/[resource]/page.tsx");
  assert.match(detailSource, /import \{ DifficultyBadge \} from "@\/components\/content\/DifficultyBadge"/);
  assert.match(detailSource, /entry\.difficulty \? <DifficultyBadge difficulty=\{entry\.difficulty\} \/> : null/);

  const resourcesSource = readSource("src/content/resources.ts");
  assert.match(resourcesSource, /difficulty\?: Difficulty;/);
  assert.match(resourcesSource, /RESOURCE_LEVELS/);
});

test("learning-path cards render DifficultyBadge only when item.difficulty is set", () => {
  const cardSource = readSource("src/components/learning-paths/LearningPathCard.tsx");
  assert.match(cardSource, /import \{ DifficultyBadge \} from "@\/components\/content\/DifficultyBadge"/);
  assert.match(cardSource, /item\.difficulty \? <DifficultyBadge difficulty=\{item\.difficulty\} \/> : null/);

  const dataSource = readSource("src/components/learning-paths/LearningPathData.ts");
  assert.match(dataSource, /difficulty\?: Difficulty;/);
});

test("quiz difficulty parser maps stars and words to Difficulty and defaults to intermediate", async () => {
  const { listQuizEntries } = await importQuizzesForDifficultyTest();
  const bySlug = Object.fromEntries(listQuizEntries().map((q) => [q.slug, q.difficulty]));

  assert.equal(bySlug["easy"], "beginner");
  assert.equal(bySlug["three-star"], "intermediate");
  assert.equal(bySlug["hard"], "advanced");
  assert.equal(bySlug["medium-hard"], "intermediate");
  assert.equal(bySlug["plain"], "intermediate");
});
