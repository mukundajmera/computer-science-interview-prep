import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const repoRoot = path.resolve(portalRoot, "..", "..");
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

async function importTypeScriptModule(relativePath) {
  const outputRoot = fs.mkdtempSync(path.join(os.tmpdir(), "portal-quiz-links-test-"));

  function writeTranspiled(inputRelativePath, outputName, replacements = []) {
    const modulePath = fileURLToPath(new URL(inputRelativePath, import.meta.url));
    const source = fs.readFileSync(modulePath, "utf-8");
    const transpiled = ts.transpileModule(source, {
      compilerOptions: {
        esModuleInterop: true,
        module: ts.ModuleKind.ES2022,
        target: ts.ScriptTarget.ES2022,
      },
    });
    let outputSource = transpiled.outputText;
    for (const [pattern, replacement] of replacements) {
      outputSource = outputSource.replace(pattern, replacement);
    }
    const outputPath = path.join(outputRoot, outputName);
    fs.writeFileSync(outputPath, outputSource);
  }

  writeTranspiled("../src/lib/slug-title.ts", "slug-title.mjs");
  writeTranspiled("../src/content/resource-policy.ts", "resource-policy.mjs", [[/from ["']@\/lib\/slug-title["']/g, 'from "./slug-title.mjs"']]);
  writeTranspiled("../src/content/coding-policy.ts", "coding-policy.mjs");
  writeTranspiled("../src/content/heading-anchors.ts", "heading-anchors.mjs");
  writeTranspiled("../src/content/diagram-paths.ts", "diagram-paths.mjs", [[/from ["']@\/lib\/slug-title["']/g, 'from "./slug-title.mjs"']]);
  fs.writeFileSync(
    path.join(outputRoot, "loader.mjs"),
    `export function fileExists(relativePath) {
      return !(globalThis.__MISSING_PORTAL_FILES__?.has(relativePath) ?? false);
    }\n`
  );
  fs.writeFileSync(
    path.join(outputRoot, "source-provenance.mjs"),
    `export function isBlockedBySourceProvenance(relativePath) {
      return globalThis.__BLOCKED_SOURCE_PATHS__?.has(relativePath) ?? false;
    }
    export function isBlockedPortalRoutePath(pathname) {
      return globalThis.__BLOCKED_PORTAL_ROUTES__?.has(pathname.replace(/\\/+$/, "") || "/") ?? false;
    }\n`
  );
  const outputName = path.basename(relativePath).replace(/\.ts$/, ".mjs");
  writeTranspiled(relativePath, outputName, [
    [
      /from ["']@\/content\/coding-policy["']/g,
      'from "./coding-policy.mjs"',
    ],
    [/from ["']@\/lib\/slug-title["']/g, 'from "./slug-title.mjs"'],
    [
      /from ["']@\/content\/resource-policy["']/g,
      'from "./resource-policy.mjs"',
    ],
    [
      /from ["']@\/content\/source-provenance["']/g,
      'from "./source-provenance.mjs"',
    ],
    [
      /from ["']@\/content\/diagram-paths["']/g,
      'from "./diagram-paths.mjs"',
    ],
    [
      /from ["']@\/content\/loader["']/g,
      'from "./loader.mjs"',
    ],
    [
      /from ["']@\/content\/heading-anchors["']/g,
      'from "./heading-anchors.mjs"',
    ],
  ]);

  return import(pathToFileURL(path.join(outputRoot, outputName)).href);
}

const { rewritePortalHref } = await importTypeScriptModule("../src/content/resource-links.ts");

test("relative Markdown links in quiz questions and explanations rewrite to routes, using each file as its own base", () => {
  const quizzesDir = path.join(repoRoot, "quizzes");
  const answersDir = path.join(quizzesDir, "answers");
  let checked = 0;
  const check = (file, slug) => {
    const md = fs.readFileSync(path.join(repoRoot, file), "utf-8");
    for (const m of md.matchAll(/\]\((\.\.?\/[^)\s]+)\)/g)) {
      const out = rewritePortalHref(m[1], file, `/quizzes/${slug}`);
      assert.equal(out.split("#")[0].endsWith(".md"), false, `${file}: ${m[1]} -> ${out}`);
      checked++;
    }
  };
  for (const f of fs.readdirSync(answersDir).filter((x) => x.endsWith("-answers.md"))) {
    check(`quizzes/answers/${f}`, f.replace("-answers.md", ""));
  }
  for (const f of fs.readdirSync(quizzesDir).filter((x) => x.endsWith("-quiz.md"))) {
    check(`quizzes/${f}`, f.replace("-quiz.md", ""));
  }
  assert.ok(checked > 100, `expected many relative links, saw ${checked}`);
  // Control: the answers key links to ../<slug>-quiz.md. Resolved from the quiz file it points outside
  // quizzes/ and is left as a dead .md href, which is why explanations must use the answers file as base.
  const link = "../hld-projects-quiz.md#question-2";
  assert.equal(rewritePortalHref(link, "quizzes/answers/hld-projects-answers.md", "/quizzes/hld-projects").includes(".md"), false);
  assert.equal(rewritePortalHref(link, "quizzes/hld-projects-quiz.md", "/quizzes/hld-projects").includes(".md"), true);
});

// Audit step 8e (P1-X06-F01): quiz question text and explanations are Markdown and must be rendered.
test("renderQuizMarkdown renders every question text and explanation and keeps the source fields", async () => {
  const { renderQuizMarkdown } = await importRender();
  const seen = [];
  const out = await renderQuizMarkdown(quiz, async (md, kind) => {
    seen.push(`${kind}:${md}`);
    return `<p>${md}</p>`;
  });
  assert.deepEqual(seen.sort(), ["explanation:```java\nint x;\n```", "question:**Parking Lot System:** how?"].sort());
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
  // Explanations live in quizzes/answers/<slug>-answers.md: relative links must resolve against that file.
  assert.match(page, /const answerFile = quiz\.answerMarkdownFile \?\? quiz\.markdownFile;/);
  assert.match(page, /kind === "explanation" \? answerFile : quiz\.markdownFile/);
});

test("QuizRunner shows rendered question text and explanation, and the question is not a heading", () => {
  const runner = read("src/components/quiz/QuizRunner.tsx");
  assert.match(runner, /dangerouslySetInnerHTML=\{\{ __html: q\.textHtml \}\}/);
  assert.match(runner, /__html: quiz\.answers\[q\.id\]\.explanationHtml as string/);
  const questionBlock = runner.slice(runner.indexOf("{q.section}"), runner.indexOf('<div className="space-y-2">'));
  assert.ok(questionBlock.includes("q.textHtml"));
  assert.equal(/<h[1-6]/.test(questionBlock), false);
  assert.match(runner, /q\.textHtml !== undefined \?/);
  // answer-key links point at #question-N, so each question card carries that id
  assert.match(runner, /key=\{q\.id\} id=\{`question-\$\{q\.id\}`\}/);
  assert.match(runner, /<span id=\{`question-\$\{q\.id\}-`\} aria-hidden="true" \/>/);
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

test("export: every internal link in quiz questions and explanations resolves to a built route and id", (t) => {
  const outDir = path.join(portalRoot, "out");
  const quizzes = path.join(outDir, "quizzes");
  if (!fs.existsSync(quizzes)) return t.diagnostic("apps/portal/out not built; export check skipped.");
  const base = "/computer-science-interview-prep";
  const idCache = new Map();
  const idsOf = (file) => {
    if (!idCache.has(file)) {
      const html = fs.readFileSync(file, "utf-8").replace(/<script[\s\S]*?<\/script>/g, "");
      idCache.set(file, new Set([...html.matchAll(/\bid="([^"]+)"/g)].map((m) => m[1])));
    }
    return idCache.get(file);
  };
  let checked = 0;
  const unresolved = [];
  for (const slug of fs.readdirSync(quizzes)) {
    const file = path.join(quizzes, slug, "index.html");
    if (!fs.existsSync(file)) continue;
    const html = fs.readFileSync(file, "utf-8");
    // question text and explanations only reach the page inside the client payload
    for (const m of html.matchAll(/href=\\+"([^"\\]*)\\+"/g)) {
      const href = m[1];
      if (/^(https?:|mailto:|#)/.test(href)) continue;
      checked++;
      const [rawPath, frag] = href.split("#");
      const full = rawPath.startsWith("/") ? rawPath : path.posix.normalize(path.posix.join(`${base}/quizzes/${slug}/`, rawPath));
      const route = full.startsWith(base) ? full.slice(base.length) : full;
      const target = path.join(outDir, route, "index.html");
      if (rawPath.endsWith(".md") || !fs.existsSync(target) || (frag && !idsOf(target).has(frag))) unresolved.push(`${slug}: ${href}`);
    }
  }
  assert.ok(checked > 100, `expected many internal links, saw ${checked}`);
  assert.deepEqual(unresolved, []);
});
import "./require-export.mjs";
