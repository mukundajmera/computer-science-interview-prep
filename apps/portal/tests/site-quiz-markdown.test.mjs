import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const read = (rel) => fs.readFileSync(path.join(portalRoot, rel), "utf-8");

async function importRender() {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), "portal-quiz-render-"));
  const out = ts.transpileModule(read("src/content/quiz-render.ts"), {
    compilerOptions: { module: ts.ModuleKind.ES2022, target: ts.ScriptTarget.ES2022 },
  }).outputText;
  fs.writeFileSync(path.join(dir, "quiz-render.mjs"), out);
  return import(pathToFileURL(path.join(dir, "quiz-render.mjs")).href);
}

const quiz = {
  slug: "q",
  timeStr: "10 minutes",
  bands: [],
  questions: [
    { id: 1, section: "A", text: "**Parking Lot System:** how?", options: [{ letter: "A", text: "x" }] },
    { id: 2, section: "A", text: "", options: [] },
  ],
  answers: { 1: { answer: "A", explanation: "```java\nint x;\n```" }, 2: { answer: "B", explanation: "" } },
};

// Audit step 8e (P1-X06-F01): quiz question text and explanations are Markdown and must be rendered.
test("renderQuizMarkdown renders every question text and explanation and keeps the source fields", async () => {
  const { renderQuizMarkdown } = await importRender();
  const seen = [];
  const out = await renderQuizMarkdown(quiz, async (md) => {
    seen.push(md);
    return `<p>${md}</p>`;
  });
  assert.deepEqual(seen.sort(), ["**Parking Lot System:** how?", "```java\nint x;\n```"].sort());
  assert.equal(out.questions[0].textHtml, "<p>**Parking Lot System:** how?</p>");
  assert.equal(out.questions[0].text, quiz.questions[0].text);
  assert.equal(out.questions[1].textHtml, "");
  assert.equal(out.answers[1].explanationHtml, "<p>```java\nint x;\n```</p>");
  assert.equal(out.answers[1].explanation, quiz.answers[1].explanation);
  assert.equal(out.answers[1].answer, "A");
  assert.equal(out.answers[2].explanationHtml, "");
  assert.deepEqual(Object.keys(out.answers), ["1", "2"]);
  assert.equal(out.slug, "q");
  assert.equal(out.timeStr, "10 minutes");
});

test("the quiz page renders the structured quiz through the portal Markdown renderer", () => {
  const page = read("src/app/quizzes/[quiz]/page.tsx");
  assert.match(page, /renderQuizMarkdown\(\s*getStructuredQuiz\(params\.quiz\)/);
  assert.match(page, /renderPortalMarkdown\(md, quiz\.markdownFile/);
});

test("QuizRunner shows rendered question text and explanation, and the question is not a heading", () => {
  const runner = read("src/components/quiz/QuizRunner.tsx");
  assert.match(runner, /dangerouslySetInnerHTML=\{\{ __html: q\.textHtml \}\}/);
  assert.match(runner, /__html: quiz\.answers\[q\.id\]\.explanationHtml as string/);
  const questionBlock = runner.slice(runner.indexOf("{q.section}"), runner.indexOf('<div className="space-y-2">'));
  assert.ok(questionBlock.includes("q.textHtml"));
  assert.equal(/<h[1-6]/.test(questionBlock), false);
  assert.match(runner, /q\.textHtml !== undefined \?/);
  assert.match(runner, /quiz\.answers\[q\.id\]\.explanationHtml !== undefined \?/);
  // plain-text fallback stays for a quiz without rendered HTML
  assert.match(runner, /whitespace-pre-wrap">\{q\.text\}/);
});

test("export: no quiz page shows raw Markdown markers in its visible text", (t) => {
  const quizzes = path.join(portalRoot, "out", "quizzes");
  if (!fs.existsSync(quizzes)) return t.diagnostic("apps/portal/out not built; export check skipped.");
  let withQuestions = 0;
  for (const slug of fs.readdirSync(quizzes)) {
    const file = path.join(quizzes, slug, "index.html");
    if (!fs.existsSync(file)) continue;
    const html = fs.readFileSync(file, "utf-8").replace(/<script[\s\S]*?<\/script>/g, "");
    if (html.includes("data-quiz-question-text")) withQuestions++;
    const visible = html.replace(/<[^>]+>/g, " ");
    const marked = visible.match(/```|\*\*[A-Za-z][^*\n]*\*\*/g) ?? [];
    assert.deepEqual(marked, [], `${slug}: raw Markdown markers in the visible page text`);
  }
  assert.ok(withQuestions >= 2, "expected rendered question text on the quiz pages");
});
