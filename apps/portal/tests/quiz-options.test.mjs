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
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), "portal-quiz-options-"));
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

test("every shipped quiz has multiple parsed options and a matching answer option", () => {
  const quizDir = path.join(repoRoot, "quizzes");
  const answerDir = path.join(quizDir, "answers");
  const quizFiles = fs.readdirSync(quizDir).filter((file) => file.endsWith("-quiz.md"));
  assert.ok(quizFiles.length > 0, "expected shipped quiz files");

  for (const file of quizFiles) {
    const slug = file.replace(/-quiz\.md$/, "");
    const answerPath = path.join(answerDir, `${slug}-answers.md`);
    if (!fs.existsSync(answerPath)) continue;

    const { questions } = parser.parseQuizFile(fs.readFileSync(path.join(quizDir, file), "utf-8"));
    const answers = parser.parseAnswerKey(fs.readFileSync(answerPath, "utf-8"));
    assert.ok(questions.length > 0, `${slug} should contain questions`);
    for (const question of questions) {
      assert.ok(question.options.length >= 2, `${slug} question ${question.id} should have at least two options`);
      const letters = question.options.map((option) => option.letter);
      assert.equal(
        new Set(letters).size,
        letters.length,
        `${slug} question ${question.id} should not have repeated option letters`
      );
      const answer = answers[question.id]?.answer;
      assert.ok(answer, `${slug} question ${question.id} should have a parsed answer`);
      assert.ok(
        question.options.some((option) => option.letter === answer),
        `${slug} question ${question.id} answer ${answer} should be one of its options`
      );
    }
    if (slug === "heap-priority-queue" || slug === "trie") {
      const q32 = questions.find((question) => question.id === 32);
      assert.equal(q32?.options.length, 4, `${slug} question 32 should have exactly 4 options`);
    }
  }
});
