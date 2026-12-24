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
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), "portal-quiz-parser-"));
  const out = ts.transpileModule(fs.readFileSync(path.join(portalRoot, "src/content/quiz-parser.ts"), "utf-8"), {
    compilerOptions: { module: ts.ModuleKind.ES2022, target: ts.ScriptTarget.ES2022 },
  }).outputText.replace('from "./loader"', 'from "./loader.mjs"');
  fs.writeFileSync(path.join(dir, "quiz-parser.mjs"), out);
  fs.writeFileSync(
    path.join(dir, "loader.mjs"),
    `import fs from "node:fs";
     export function loadFile(p) { try { return fs.readFileSync(${JSON.stringify(repoRoot)} + "/" + p, "utf-8"); } catch { return null; } }\n`
  );
  return import(pathToFileURL(path.join(dir, "quiz-parser.mjs")).href);
}
const parser = await importParser();

// Audit step 8e (X06-F01 follow-up): a non-question heading ends the question or explanation.
const QUIZ = `# Demo Quiz

## Section 1: Basics (2 questions)
*Warm up.*

### Question 1
First question?

A) one
B) two

### Question 2
Second question?
\`\`\`java
int x = 1;
\`\`\`

A) one
B) two

---

## Section 2: Advanced (1 question)
*Harder ones.*

### Question 3
Third?

A) one
B) two

## Written Drills
### Drill A
Explain something.
`;

const ANSWERS = `# Demo Answers

## Answers

## Question 1

1. **A** - one

**Explanation:** because.

## Question 2

2. **B** - two

**Explanation:** because two.

## Section 2: Advanced (1 question)
*Harder ones.*

## Question 3

3. **A** - one

**Explanation:** because three.

## Distribution
- A: 2
`;

test("parseQuizFile ends a question at the next section heading, subtitle or drill block", () => {
  const { questions } = parser.parseQuizFile(QUIZ);
  assert.deepEqual(questions.map((q) => q.id), [1, 2, 3]);
  assert.equal(questions[0].text, "First question?");
  assert.equal(questions[1].text, "Second question?\n```java\nint x = 1;\n```");
  assert.equal(questions[2].text, "Third?");
  assert.deepEqual(questions.map((q) => q.section), ["Basics (2 questions)", "Basics (2 questions)", "Advanced (1 question)"]);
  assert.deepEqual(questions.map((q) => q.options.length), [2, 2, 2]);
});

test("parseAnswerKey ends an explanation at the next heading and keeps the answers", () => {
  const answers = parser.parseAnswerKey(ANSWERS);
  assert.deepEqual(Object.keys(answers), ["1", "2", "3"]);
  assert.deepEqual(Object.values(answers).map((a) => a.answer), ["A", "B", "A"]);
  assert.equal(answers[1].explanation, "**Explanation:** because.");
  assert.equal(answers[2].explanation, "**Explanation:** because two.");
  assert.equal(answers[3].explanation, "**Explanation:** because three.");
});

test("no real quiz question or explanation contains a heading line", () => {
  let quizzes = 0;
  for (const f of fs.readdirSync(path.join(repoRoot, "quizzes")).filter((x) => x.endsWith("-quiz.md"))) {
    const slug = f.replace("-quiz.md", "");
    if (!fs.existsSync(path.join(repoRoot, "quizzes/answers", `${slug}-answers.md`))) continue;
    const quiz = parser.getStructuredQuiz(slug);
    quizzes++;
    for (const q of quiz.questions) assert.equal(/^#{1,6}\s/m.test(q.text), false, `${slug} question ${q.id}`);
    for (const [id, a] of Object.entries(quiz.answers)) assert.equal(/^#{1,6}\s/m.test(a.explanation), false, `${slug} explanation ${id}`);
  }
  assert.ok(quizzes >= 30, `expected the structured quizzes, saw ${quizzes}`);
});

test("parseAnswerKey keeps explanations in the '### Question N' answer format and stops at a section heading", () => {
  const key = `# Key

### Question 1
**Answer: B**
Because of reasons.

### Question 2
**Answer: C**
Second reason.

## Scoring
Not part of question 2.
`;
  const answers = parser.parseAnswerKey(key);
  assert.deepEqual(Object.values(answers).map((a) => a.answer), ["B", "C"]);
  assert.equal(answers[1].explanation, "Because of reasons.");
  assert.equal(answers[2].explanation, "Second reason.");
});

// Review follow-up: "**Answer: B)**\ntext\n---" is a Setext heading, so a trailing rule turned the
// whole explanation into an <h2>. Rules are dropped when parsing.
test("parseAnswerKey drops bare '---' lines so an explanation cannot become a Setext heading", () => {
  const key = `### Question 1
**Answer: B) two**
Because two is right.
---

### Question 2
**Answer: A) one**
---
`;
  const answers = parser.parseAnswerKey(key);
  assert.equal(answers[1].answer, "B");
  assert.equal(answers[1].explanation, "Because two is right.");
  assert.equal(answers[2].answer, "A");
  assert.equal(answers[2].explanation, "");
});

test("every shipped quiz question and explanation renders without headings, rules or stray Markdown", async () => {
  const { unified } = await import("unified");
  const { default: remarkParse } = await import("remark-parse");
  const { default: remarkGfm } = await import("remark-gfm");
  const { default: remarkRehype } = await import("remark-rehype");
  const { default: rehypeStringify } = await import("rehype-stringify");
  const proc = unified().use(remarkParse).use(remarkGfm).use(remarkRehype).use(rehypeStringify);
  const problems = [];
  let fragments = 0;
  for (const f of fs.readdirSync(path.join(repoRoot, "quizzes")).filter((x) => x.endsWith("-quiz.md"))) {
    const slug = f.replace("-quiz.md", "");
    if (!fs.existsSync(path.join(repoRoot, "quizzes/answers", `${slug}-answers.md`))) continue;
    const quiz = parser.getStructuredQuiz(slug);
    const texts = [
      ...quiz.questions.map((q) => [`question ${q.id}`, q.text]),
      ...Object.entries(quiz.answers).map(([id, a]) => [`explanation ${id}`, a.explanation]),
    ];
    for (const [label, md] of texts) {
      if (!md) continue;
      fragments++;
      const html = String(await proc.process(md)).trim();
      const visible = html.replace(/<pre[\s\S]*?<\/pre>/g, "").replace(/<code>[\s\S]*?<\/code>/g, "").replace(/<[^>]+>/g, " ");
      if (/<h[1-6][\s>]/.test(html)) problems.push(`${slug} ${label}: heading element`);
      if (/^<hr|<hr>$/.test(html)) problems.push(`${slug} ${label}: horizontal rule at an edge`);
      if (/\*\*/.test(visible)) problems.push(`${slug} ${label}: stray **`);
      if (/\\\|/.test(visible)) problems.push(`${slug} ${label}: escaped pipe`);
      if (/\|\s*:?-{3,}/.test(visible)) problems.push(`${slug} ${label}: unconverted table`);
    }
  }
  assert.ok(fragments > 2000, `expected the shipped fragments, saw ${fragments}`);
  assert.deepEqual(problems, []);
});
