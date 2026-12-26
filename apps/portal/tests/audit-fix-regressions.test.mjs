import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test from "node:test";
import ts from "typescript";

const root = path.resolve(path.dirname(new URL(import.meta.url).pathname), "..");
const read = (file) => fs.readFileSync(path.join(root, file), "utf8");

test("start curriculum map covers coding, case studies, and practice in learner language", () => {
  const source = read("src/app/start/page.tsx");
  for (const href of ["/coding", "/case-studies", "/quizzes", "/flashcards", "/interview"]) assert.ok(source.includes(`link: "${href}"`));
  assert.match(source, /Compare your design with the model solutions/);
  assert.doesNotMatch(source, /STRONG-ANSWER/);
  const assessment = read("src/components/start/level-assessment.tsx");
  assert.match(assessment, /I am not familiar with these concepts yet/);
  assert.match(assessment, /Your current preparation aligns with the/);
  assert.doesNotMatch(assessment, /What are those\?|You are testing at a/);
});

test("pattern page renders both distinct source documents", () => {
  const source = read("src/app/patterns/[category]/[pattern]/page.tsx");
  assert.match(source, /pattern\.docs\.theory, pattern\.docs\.readme/);
  assert.match(source, /sections=\{sections\.filter/);
});

test("flashcard content removes subsection debris and exposes deck context", () => {
  const source = read("src/content/flashcards.ts");
  const declaration = source.match(/export function cleanCardText\([\s\S]*?\n}/)?.[0];
  const backDeclaration = source.match(/export function cleanBackText\([\s\S]*?\n}/)?.[0];
  assert.ok(declaration);
  assert.ok(backDeclaration);
  const compile = (input) => ts.transpileModule(input, { compilerOptions: { target: ts.ScriptTarget.ES2022 } }).outputText.replace(/^export /gm, "");
  const cleanCardText = new Function(`${compile(declaration)}; return cleanCardText;`)();
  const cleanBackText = new Function(`${compile(`${declaration}\n${backDeclaration}`)}; return cleanBackText;`)();
  assert.equal(cleanCardText("Question\n---\n## Next section\n<p align=\"center\">footer</p>"), "Question");
  assert.equal(cleanBackText("Answer\nBack: repeated answer"), "Answer\nrepeated answer");
  const page = read("src/app/flashcards/[deck]/page.tsx");
  assert.match(page, /deckData\.description/);
  assert.match(page, /DifficultyBadge/);
});

test("solution reveal keeps sequence navigation and returns to the interview hub", () => {
  const page = read("src/app/reveal/solution/[type]/[slug]/page.tsx");
  assert.match(page, /prev=\{nav\.prev\}/);
  assert.match(page, /next=\{nav\.next\}/);
  assert.match(page, /backHref="\/interview"/);
});

test("GenAI concept breadcrumbs link to the existing section hub", () => {
  const source = read("src/lib/breadcrumbs.ts");
  assert.match(source, /segments\[0\] === "genai" && segments\[1\] === "concepts"/);
  assert.match(source, /href: "\/genai"/);
});

test("quiz titles preserve OS and RAG acronyms in the page and metadata source", () => {
  const source = read("src/content/quizzes.ts");
  assert.match(source, /"os-concurrency": "OS & Concurrency Quiz"/);
  assert.match(source, /"rag-vector-db": "RAG and Vector DB Quiz"/);
  assert.match(read("src/app/quizzes/[quiz]/page.tsx"), /📋 \{quiz\.title\}/);
});

test("interview problem title uses the corrected LSM acronym capitalization", () => {
  assert.match(read("src/components/interview/interview-data.ts"), /title: "Key-Value Store \(LSM\)"/);
});

test("progress page explains what is excluded from curriculum completion counts", () => {
  assert.match(read("src/components/progress/ProgressDashboard.tsx"), /Start Here, Resources, and this Progress Tracker are navigation tools/);
});
