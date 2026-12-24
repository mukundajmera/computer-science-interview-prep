import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const repoRoot = path.resolve(portalRoot, "..", "..");

async function importParser() {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), "portal-quiz-answers-"));
  const source = fs.readFileSync(path.join(portalRoot, "src/content/quiz-parser.ts"), "utf-8");
  const output = ts.transpileModule(source, {
    compilerOptions: { module: ts.ModuleKind.ES2022, target: ts.ScriptTarget.ES2022 },
  }).outputText.replace('from "./loader"', 'from "./loader.mjs"');
  fs.writeFileSync(path.join(dir, "quiz-parser.mjs"), output);
  fs.writeFileSync(
    path.join(dir, "loader.mjs"),
    `import fs from "node:fs";
     export function loadFile(p) { try { return fs.readFileSync(${JSON.stringify(repoRoot)} + "/" + p, "utf-8"); } catch { return null; } }\n`
  );
  return import(pathToFileURL(path.join(dir, "quiz-parser.mjs")).href);
}

const parser = await importParser();

test("parseAnswerKey accepts the shipped bold answer formats", () => {
  const key = `### Question 1
**Answer: B**

### Question 2
**Answer: D) Token Bucket**

### Question 3
**Answer:** B) text

### Question 4
**Answer:** C
`;
  const answers = parser.parseAnswerKey(key);
  assert.deepEqual(Object.values(answers).map((answer) => answer.answer), ["B", "D", "B", "C"]);
});

test("all shipped answer keys yield answers for their quiz questions", () => {
  const quizDir = path.join(repoRoot, "quizzes");
  const answerDir = path.join(quizDir, "answers");
  const quizFiles = fs.readdirSync(quizDir).filter((file) => file.endsWith("-quiz.md"));
  let checked = 0;

  for (const file of quizFiles) {
    const slug = file.replace(/-quiz\.md$/, "");
    const answerPath = path.join(answerDir, `${slug}-answers.md`);
    if (!fs.existsSync(answerPath)) continue;

    const { questions } = parser.parseQuizFile(fs.readFileSync(path.join(quizDir, file), "utf-8"));
    const answers = parser.parseAnswerKey(fs.readFileSync(answerPath, "utf-8"));
    for (const question of questions) {
      const answer = answers[question.id]?.answer;
      assert.ok(answer, `${slug} question ${question.id} should have a parsed answer`);
      assert.ok(
        answers[question.id]?.explanation?.trim(),
        `${slug} question ${question.id} should have a non-empty explanation`
      );
      assert.ok(
        question.options.some((option) => option.letter === answer),
        `${slug} question ${question.id} answer ${answer} should be one of its options`
      );
      checked++;
    }
    if (slug === "ai-coding-interviews") {
      assert.equal(answers[9]?.answer, "B", "ai-coding-interviews question 9 should use the answer key letter");
    }
  }
  assert.ok(checked > 0, "expected quiz questions with answer files");
});
