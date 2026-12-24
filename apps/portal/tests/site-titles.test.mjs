import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test from "node:test";
import { createRequire } from "node:module";
import { fileURLToPath, pathToFileURL } from "node:url";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const require = createRequire(path.join(portalRoot, "package.json"));
const ts = require("typescript");
const dir = fs.mkdtempSync(path.join(portalRoot, ".tmp-titles-"));
test.after(() => fs.rmSync(dir, { recursive: true, force: true }));
const read = (rel) => fs.readFileSync(path.join(portalRoot, rel), "utf-8");
fs.writeFileSync(
  path.join(dir, "route-titles.mjs"),
  ts.transpileModule(read("src/lib/route-titles.ts"), {
    compilerOptions: { module: ts.ModuleKind.ES2022, target: ts.ScriptTarget.ES2022 },
  }).outputText
);
fs.writeFileSync(path.join(dir, "article-metadata.mjs"), "export function buildArticleMetadata(x) { return { built: x }; }\n");
fs.writeFileSync(
  path.join(dir, "page-metadata.mjs"),
  ts
    .transpileModule(read("src/lib/page-metadata.ts"), {
      compilerOptions: { module: ts.ModuleKind.ES2022, target: ts.ScriptTarget.ES2022 },
    })
    .outputText.replace('"@/lib/article-metadata"', '"./article-metadata.mjs"')
    .replace('"@/lib/route-titles"', '"./route-titles.mjs"')
);
const rt = await import(pathToFileURL(path.join(dir, "route-titles.mjs")).href);

const pm = await import(pathToFileURL(path.join(dir, "page-metadata.mjs")).href);
test("pageMetadata and hubMetadata pass the route title, href and description through", () => {
  assert.deepEqual(pm.pageMetadata("/x/y", { title: "T", description: "D" }), { built: { title: "T", href: "/x/y", description: "D" } });
  assert.deepEqual(pm.hubMetadata("/lld"), { built: { title: rt.HUB_META["/lld"].title, href: "/lld", description: rt.HUB_META["/lld"].description } });
  assert.throws(() => pm.hubMetadata("/nope"), /No hub metadata/);
});

test("interview and solution titles name the problem and its type, so LLD and HLD twins differ", () => {
  const a = rt.interviewSessionMeta("Parking Lot", "lld");
  const b = rt.interviewSessionMeta("Parking Lot", "hld");
  assert.equal(a.title, "Parking Lot (LLD) Interview Practice");
  assert.notEqual(a.title, b.title);
  assert.ok(a.description.includes("Parking Lot") && a.description.includes("LLD"));
  assert.equal(rt.solutionRevealMeta("Parking Lot", "hld").title, "Parking Lot (HLD) Solution");
  assert.equal(rt.solutionRevealMeta("Two Sum", "coding").title, "Two Sum (Coding) Solution");
  assert.equal(rt.interviewTypeLabel("genai"), "GenAI");
  assert.equal(rt.interviewTypeLabel("system"), "System");
});

test("quiz, answers, deck, resource, theory and pattern-category titles", () => {
  assert.equal(rt.quizMeta("Solid Quiz").title, "Solid Quiz");
  assert.equal(rt.quizAnswersMeta("Solid Quiz").title, "Solid Quiz Answers");
  assert.ok(rt.quizAnswersMeta("Solid Quiz").description.includes("Solid Quiz"));
  assert.equal(rt.flashcardDeckMeta("GenAI Basics").title, "GenAI Basics Flashcards");
  assert.equal(rt.resourceDetailMeta("Study Plan", "Study Plans").title, "Study Plan");
  assert.ok(rt.resourceDetailMeta("Study Plan", "Study Plans").description.includes("study plans"));
  assert.deepEqual(rt.resourceCategoryMeta("Cheatsheets", "d"), { title: "Cheatsheets", description: "d" });
  assert.equal(rt.theoryAreaMeta("Networking").title, "Networking Theory");
  assert.equal(rt.patternCategoryMeta("Creational").title, "Creational Design Patterns");
});

test("trackTitle labels each track so twin titles differ", () => {
  const all = ["lld", "hld", "hldConcept", "theory", "coding"].map((t) => rt.trackTitle("Api Gateway", t));
  assert.deepEqual(all, ["Api Gateway (LLD)", "Api Gateway (HLD)", "Api Gateway (HLD Concept)", "Api Gateway (Theory)", "Api Gateway (Coding)"]);
  assert.equal(new Set(all).size, 5);
});

const HUBS = ["/lld", "/hld", "/hld-concepts", "/coding", "/case-studies", "/genai", "/genai/concepts", "/genai/lld", "/genai/hld", "/interview", "/quizzes", "/resources", "/theory", "/patterns", "/progress"];
test("every hub has its own title and description, and its page exports them", () => {
  const titles = new Set();
  const descs = new Set();
  for (const href of HUBS) {
    const m = rt.HUB_META[href];
    assert.ok(m && m.title.length > 3 && m.description.length > 20, href);
    assert.ok(!/System Design Prep/.test(m.title), `${href} title is not the site title`);
    titles.add(m.title);
    descs.add(m.description);
    const page = read(`src/app${href}/page.tsx`);
    assert.ok(page.includes(`export const metadata = hubMetadata("${href}");`), `${href} page exports hub metadata`);
  }
  assert.equal(titles.size, HUBS.length);
  assert.equal(descs.size, HUBS.length);
  assert.deepEqual(Object.keys(rt.HUB_META).sort(), [...HUBS].sort());
});

test("dynamic routes export generateMetadata with the right title helper", () => {
  const expect = [
    ["interview/[type]/[project]", "interviewSessionMeta(problem.title, problem.type)"],
    ["reveal/solution/[type]/[slug]", "solutionRevealMeta(problem.title, problem.type)"],
    ["reveal/quiz-answer/[quiz]", "quizAnswersMeta(quiz.title)"],
    ["quizzes/[quiz]", "quizMeta(quiz.title)"],
    ["flashcards/[deck]", "flashcardDeckMeta(deck.title)"],
    ["resources/[category]/[resource]", "resourceDetailMeta(entry.title,"],
    ["resources/[category]", "resourceCategoryMeta(category.label, category.description)"],
    ["theory/[topicArea]", "theoryAreaMeta(slugToTitle(params.topicArea))"],
    ["patterns/[category]", "patternCategoryMeta(slugToTitle(params.category))"],
  ];
  for (const [p, call] of expect) {
    const s = read(`src/app/${p}/page.tsx`);
    assert.match(s, /export function generateMetadata\(/, p);
    assert.ok(s.includes(call), `${p} uses ${call}`);
  }
  const tracks = [
    ["lld/[project]", "project", "lld"],
    ["hld/[project]", "project", "hld"],
    ["hld-concepts/[concept]", "concept", "hldConcept"],
    ["theory/[topicArea]/[article]", "article", "theory"],
    ["coding/[topic]", "topic", "coding"],
  ];
  for (const [p, v, t] of tracks) {
    assert.ok(read(`src/app/${p}/page.tsx`).includes(`title: trackTitle(${v}.title, "${t}"),`), `${p} labels its track`);
  }
});

const outDir = path.join(portalRoot, "out");
test("export: every page has its own title; only the home page and the /start-here redirect use the site title", (t) => {
  if (!fs.existsSync(outDir)) return t.diagnostic("apps/portal/out not built; export check skipped.");
  const titles = new Map();
  const walk = (d) => {
    for (const e of fs.readdirSync(d, { withFileTypes: true })) {
      const p = path.join(d, e.name);
      if (e.isDirectory()) walk(p);
      else if (e.name === "index.html") {
        const m = fs.readFileSync(p, "utf-8").match(/<title>(.*?)<\/title>/);
        const rel = path.relative(outDir, p).split(path.sep).slice(0, -1).join("/") || "/";
        assert.ok(m, `${rel} has a title`);
        titles.set(rel, m[1]);
      }
    }
  };
  walk(outDir);
  assert.ok(titles.size > 700);
  const slugLike = [...titles].filter(([, v]) => /\([A-Za-z]+-[A-Za-z-]+\)/.test(v));
  assert.deepEqual(slugLike, [], "no raw type slug such as (Genai-hld) in a title");
  const site = [...titles].filter(([, v]) => v === "System Design Prep").map(([k]) => k).sort();
  assert.deepEqual(site, ["/", "start-here"]);
  const byTitle = new Map();
  for (const [k, v] of titles) if (!site.includes(k)) byTitle.set(v, [...(byTitle.get(v) ?? []), k]);
  const dups = [...byTitle].filter(([, v]) => v.length > 1);
  assert.deepEqual(dups, [], "page titles are unique");
});

test("every interview type in use has a proper label (no raw slugs such as Genai-hld)", () => {
  const data = read("src/components/interview/interview-data.ts");
  const union = data.slice(data.indexOf("export type InterviewType ="), data.indexOf(";", data.indexOf("export type InterviewType =")));
  const declared = [...union.matchAll(/"([a-z-]+)"/g)].map((m) => m[1]);
  const used = [...new Set([...data.matchAll(/^\s*type: "([a-z-]+)",/gm)].map((m) => m[1]))];
  assert.ok(declared.length >= 6 && used.length >= 3);
  for (const t of used) assert.ok(declared.includes(t), `${t} is a declared type`);
  const labels = declared.map((t) => rt.interviewTypeLabel(t));
  for (const [i, l] of labels.entries()) {
    assert.ok(!l.includes("-") && /^[A-Z]/.test(l), `${declared[i]} -> ${l}`);
    for (const m of [rt.interviewSessionMeta("X", declared[i]), rt.solutionRevealMeta("X", declared[i])]) assert.ok(!/-/.test(m.title), m.title);
  }
  assert.equal(new Set(labels).size, labels.length);
  assert.equal(rt.interviewTypeLabel("genai-hld"), "GenAI HLD");
  assert.equal(rt.interviewTypeLabel("genai-lld"), "GenAI LLD");
  assert.equal(rt.interviewTypeLabel("salary-negotiation"), "Salary Negotiation");
  assert.equal(rt.interviewTypeLabel("future-type"), "Future Type");
  assert.equal(rt.solutionRevealMeta("AI Coding Copilot", "genai-hld").title, "AI Coding Copilot (GenAI HLD) Solution");
});
import "./require-export.mjs";
