import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

// Pure navigation helpers for the reveal pages and the breadcrumb trail. No build needed, so CI runs this.
const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const dir = fs.mkdtempSync(path.join(os.tmpdir(), "portal-revealnav-"));
test.after(() => fs.rmSync(dir, { recursive: true, force: true }));
const compile = (src) =>
  ts.transpileModule(src, { compilerOptions: { module: ts.ModuleKind.ES2022, target: ts.ScriptTarget.ES2022 } }).outputText;
const read = (rel) => fs.readFileSync(path.join(portalRoot, rel), "utf-8");
const fix = (js, pairs) => pairs.reduce((acc, [from, to]) => acc.replace(from, to), js);

fs.writeFileSync(path.join(dir, "neighbors.mjs"), compile(read("src/content/neighbors.ts")));
fs.writeFileSync(
  path.join(dir, "interview-nav.mjs"),
  fix(compile(read("src/content/interview-nav.ts")), [['"./neighbors"', '"./neighbors.mjs"']])
);
fs.writeFileSync(
  path.join(dir, "reveal-nav.mjs"),
  fix(compile(read("src/content/reveal-nav.ts")), [
    ['"./interview-nav"', '"./interview-nav.mjs"'],
    ['"./neighbors"', '"./neighbors.mjs"'],
  ])
);
// slugToTitle is the real function, cut out of utils.ts (the rest of utils.ts needs the app's path aliases).
const utilsSrc = read("src/lib/utils.ts");
const fn = utilsSrc.match(/export function slugToTitle[\s\S]*?\n\}\n/);
assert.ok(fn, "slugToTitle not found in utils.ts");
fs.writeFileSync(path.join(dir, "utils.mjs"), compile(fn[0]));
fs.writeFileSync(
  path.join(dir, "breadcrumbs.mjs"),
  fix(compile(read("src/lib/breadcrumbs.ts")), [['"@/lib/utils"', '"./utils.mjs"']])
);
const { quizAnswerNav, solutionNav } = await import(pathToFileURL(path.join(dir, "reveal-nav.mjs")).href);
const { buildCrumbs } = await import(pathToFileURL(path.join(dir, "breadcrumbs.mjs")).href);

const Q = (slug, hasAnswers) => ({ slug, title: `Quiz ${slug}`, hasAnswers });
const quizzes = [Q("a", true), Q("b", false), Q("c", true), Q("d", true), Q("e", false)];
const hrefs = (r) => [r.prev && r.prev.href, r.next && r.next.href];

test("quiz answer pages chain only the quizzes that have answers, in quiz index order", () => {
  assert.deepEqual(hrefs(quizAnswerNav(quizzes, "a")), [null, "/reveal/quiz-answer/c"]);
  assert.deepEqual(hrefs(quizAnswerNav(quizzes, "c")), ["/reveal/quiz-answer/a", "/reveal/quiz-answer/d"]);
  assert.deepEqual(hrefs(quizAnswerNav(quizzes, "d")), ["/reveal/quiz-answer/c", null]);
  assert.deepEqual(quizAnswerNav(quizzes, "c").next, { href: "/reveal/quiz-answer/d", title: "Quiz d" });
});

test("a quiz without answers or an unknown quiz has no answer neighbours", () => {
  assert.deepEqual(hrefs(quizAnswerNav(quizzes, "b")), [null, null]);
  assert.deepEqual(hrefs(quizAnswerNav(quizzes, "zzz")), [null, null]);
  assert.deepEqual(hrefs(quizAnswerNav([Q("only", true)], "only")), [null, null]);
});

const P = (type, slug) => ({ type, slug, title: `T ${slug}` });
const flat = [P("hld", "h1"), P("hld", "h2"), P("lld", "l1"), P("hld", "h3"), P("lld", "l2"), P("coding", "c1"), P("coding", "c2")];

test("solution pages chain within the same track and point at the reveal route", () => {
  assert.deepEqual(hrefs(solutionNav(flat, "hld", "h2")), ["/reveal/solution/hld/h1", "/reveal/solution/hld/h3"]);
  assert.deepEqual(hrefs(solutionNav(flat, "hld", "h1")), [null, "/reveal/solution/hld/h2"]);
  assert.deepEqual(hrefs(solutionNav(flat, "lld", "l2")), ["/reveal/solution/lld/l1", null]);
  assert.deepEqual(hrefs(solutionNav(flat, "coding", "c1")), [null, "/reveal/solution/coding/c2"]);
  assert.deepEqual(hrefs(solutionNav(flat, "coding", "c2")), ["/reveal/solution/coding/c1", null]);
  assert.deepEqual(solutionNav(flat, "hld", "h2").prev, { href: "/reveal/solution/hld/h1", title: "T h1" });
});

test("solution pages never link across tracks", () => {
  for (const p of flat) {
    const r = solutionNav(flat, p.type, p.slug);
    for (const l of [r.prev, r.next]) if (l) assert.ok(l.href.startsWith(`/reveal/solution/${p.type}/`));
  }
});

const routes = ["/quizzes", "/quizzes/ai-coding-interview", "/interview", "/interview/lld/live-comments", "/coding", "/coding/two-pointers"];
const shape = (cs) => cs.map((c) => [c.label, c.href, c.isCurrent, c.isRoute]);

test("a quiz answer page's trail links Quizzes and the quiz, and ends on Answers", () => {
  assert.deepEqual(shape(buildCrumbs("/reveal/quiz-answer/ai-coding-interview", routes)), [
    ["Quizzes", "/quizzes", false, true],
    ["Ai Coding Interview", "/quizzes/ai-coding-interview", false, true],
    ["Answers", "/reveal/quiz-answer/ai-coding-interview", true, false],
  ]);
});

test("a solution page's trail links Interview Mode and the session, and ends on Solution", () => {
  assert.deepEqual(shape(buildCrumbs("/reveal/solution/lld/live-comments", routes)), [
    ["Interview Mode", "/interview", false, true],
    ["Live Comments", "/interview/lld/live-comments", false, true],
    ["Solution", "/reveal/solution/lld/live-comments", true, false],
  ]);
});

test("the session or quiz crumb is not a link when that route is unknown", () => {
  const c = buildCrumbs("/reveal/solution/lld/nope", routes);
  assert.equal(c[1].isRoute, false);
  assert.equal(buildCrumbs("/reveal/quiz-answer/nope", routes)[1].isRoute, false);
});

test("other paths keep the plain trail: one crumb per segment, linked when the route is known", () => {
  assert.deepEqual(shape(buildCrumbs("/coding/two-pointers", routes)), [
    ["Coding", "/coding", false, true],
    ["Two Pointers", "/coding/two-pointers", true, true],
  ]);
  assert.deepEqual(shape(buildCrumbs("/unknown/page", routes)), [
    ["Unknown", "/unknown", false, false],
    ["Page", "/unknown/page", true, false],
  ]);
});

test("reveal paths of another shape fall back to the plain trail", () => {
  assert.deepEqual(shape(buildCrumbs("/reveal/solution/lld", routes)).map((c) => c[0]), ["Reveal", "Solution", "Lld"]);
  assert.deepEqual(shape(buildCrumbs("/reveal", routes)).map((c) => c[0]), ["Reveal"]);
});
