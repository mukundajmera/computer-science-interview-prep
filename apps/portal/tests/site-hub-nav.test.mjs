import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const dir = fs.mkdtempSync(path.join(os.tmpdir(), "portal-hubnav-"));
test.after(() => fs.rmSync(dir, { recursive: true, force: true }));
const read = (rel) => fs.readFileSync(path.join(portalRoot, rel), "utf-8");
const compile = (src) =>
  ts.transpileModule(src, { compilerOptions: { module: ts.ModuleKind.ES2022, target: ts.ScriptTarget.ES2022 } }).outputText;
fs.writeFileSync(path.join(dir, "hub-nav.mjs"), compile(read("src/lib/hub-nav.ts")).replace(/^import .*$/m, ""));
const fn = read("src/lib/utils.ts").match(/export function slugToTitle[\s\S]*?\n\}\n/);
fs.writeFileSync(path.join(dir, "utils.mjs"), compile(fn[0]));
fs.writeFileSync(
  path.join(dir, "breadcrumbs.mjs"),
  compile(read("src/lib/breadcrumbs.ts")).replace('"@/lib/utils"', '"./utils.mjs"')
);
const { onboardingNav, firstLesson } = await import(pathToFileURL(path.join(dir, "hub-nav.mjs")).href);
const { buildCrumbs } = await import(pathToFileURL(path.join(dir, "breadcrumbs.mjs")).href);

test("Start Here sits between Home and Learning Paths", () => {
  const n = onboardingNav("start");
  assert.deepEqual(n.prev, { href: "/", title: "Home" });
  assert.deepEqual(n.next, { href: "/learning-paths", title: "Learning Paths" });
  assert.equal(n.backHref, "/");
});

test("Learning Paths sits between Start Here and Theory", () => {
  const n = onboardingNav("learning-paths");
  assert.deepEqual(n.prev, { href: "/start", title: "Start Here" });
  assert.deepEqual(n.next, { href: "/theory", title: "Theory" });
  assert.equal(n.backHref, "/progress");
  assert.ok(n.backLabel.length > 0);
});

test("the first lesson is the first item of the ordered list", () => {
  const items = [
    { href: "/coding/a", title: "A", extra: 1 },
    { href: "/coding/b", title: "B" },
  ];
  assert.deepEqual(firstLesson(items), { href: "/coding/a", title: "A" });
  assert.equal(firstLesson([]), null);
});

const routes = ["/genai", "/genai/concepts/rag", "/theory", "/theory/os"];
const shape = (cs) => cs.map((c) => [c.label, c.href, c.isCurrent, c.isRoute]);

test("the GenAI concepts crumb links to /genai when /genai is a route", () => {
  assert.deepEqual(shape(buildCrumbs("/genai/concepts/rag", routes)), [
    ["Genai", "/genai", false, true],
    ["Concepts", "/genai", false, true],
    ["Rag", "/genai/concepts/rag", true, true],
  ]);
});

test("the alias is not applied without its target route, to the current page, or elsewhere", () => {
  assert.deepEqual(shape(buildCrumbs("/genai/concepts/rag", [])).map((c) => c[3]), [false, false, false]);
  assert.deepEqual(buildCrumbs("/genai/concepts/rag", []).map((c) => c.href), ["/genai", "/genai/concepts", "/genai/concepts/rag"]);
  assert.deepEqual(shape(buildCrumbs("/genai/concepts", routes))[1], ["Concepts", "/genai/concepts", true, false]);
  assert.deepEqual(shape(buildCrumbs("/theory/os", routes)), [
    ["Theory", "/theory", false, true],
    ["Os", "/theory/os", true, true],
  ]);
});

test("pages wire the helpers: start and learning-paths use SiblingNav, coding and genai link the first lesson", () => {
  for (const [file, page] of [["src/app/start/page.tsx", "start"], ["src/app/learning-paths/page.tsx", "learning-paths"]]) {
    const s = read(file);
    assert.match(s, /<SiblingNav kind="page" \{\.\.\.onboardingNav\("([a-z-]+)"\)\} \/>/);
    assert.equal(s.match(/onboardingNav\("([a-z-]+)"\)/)[1], page);
  }
  assert.match(read("src/app/coding/page.tsx"), /firstLesson\(codingTopics\)[\s\S]*href=\{first\.href\}/);
  assert.match(read("src/app/genai/page.tsx"), /firstLesson\(genaiConcepts\)[\s\S]*href=\{first\.href\}/);
  assert.match(read("src/app/progress/page.tsx"), /href: item\.href/);
});

const outDir = path.join(portalRoot, "out");
const BASE = "/computer-science-interview-prep";
const page = (r) => fs.readFileSync(path.join(outDir, r, "index.html"), "utf-8");
const has = (html, href, text) =>
  [...html.matchAll(/<a [^>]*href="([^"]+)"[^>]*>([\s\S]*?)<\/a>/g)].some(
    (m) => m[1] === BASE + href + "/" && m[2].replace(/<[^>]*>/g, "").includes(text)
  );

test("export: hub pages carry the new links", (t) => {
  if (!fs.existsSync(outDir)) return t.diagnostic("apps/portal/out not built; export check skipped.");
  const start = page("/start");
  assert.ok(has(start, "/learning-paths", "Learning Paths") && has(start, "", "Home"), "start prev/next");
  const lp = page("/learning-paths");
  assert.ok(has(lp, "/start", "Start Here") && has(lp, "/theory", "Theory"), "learning paths prev/next");
  const reg = (r) => {
    const h = page(r);
    const m = h.match(/<a [^>]*href="([^"]+)"[^>]*>(?:Start with the first lesson|Recommended first lesson)/);
    return m && m[1];
  };
  const c = reg("/coding"), g = reg("/genai");
  assert.ok(c && c.startsWith(BASE + "/coding/"), "coding first lesson");
  assert.ok(g && g.startsWith(BASE + "/genai/concepts/"), "genai first lesson");
  assert.ok(fs.existsSync(path.join(outDir, c.slice(BASE.length), "index.html")), "coding first lesson resolves");
  assert.ok(fs.existsSync(path.join(outDir, g.slice(BASE.length), "index.html")), "genai first lesson resolves");
  const concept = page(g.slice(BASE.length));
  const crumb = concept.match(/<nav[^>]*aria-label="Breadcrumb"[\s\S]*?<\/nav>/);
  assert.ok(crumb && /href="[^"]*\/genai\/"[^>]*>Concepts</.test(crumb[0]), "concepts crumb links to /genai");
});
