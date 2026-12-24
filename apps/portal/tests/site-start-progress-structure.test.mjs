import assert from "node:assert/strict";
import fs from "node:fs";
import test from "node:test";

const read = (p) => fs.readFileSync(new URL(p, import.meta.url), "utf-8");

// Audit step 9j: CORE-01-F05 (map skipped 05), F09 (heading levels skip), F20 (progress omits separately tracked sections).
export function headingSkips(html) {
  const levels = [...html.matchAll(/<h([1-6])[\s>]/g)].map((m) => Number(m[1]));
  const skips = [];
  for (let i = 1; i < levels.length; i++) if (levels[i] > levels[i - 1] + 1) skips.push(`h${levels[i - 1]}->h${levels[i]}`);
  return skips;
}

test("heading skip detector", () => {
  assert.deepEqual(headingSkips("<h2>a</h2><h4>b</h4>"), ["h2->h4"]);
  assert.deepEqual(headingSkips("<h2>a</h2><h3>b</h3><h2>c</h2>"), []);
});

test("start curriculum map has contiguous section ids 00-06 including Coding Patterns", () => {
  const src = read("../src/app/start/page.tsx");
  const ids = [...src.matchAll(/\{ id: "(\d\d)", title: "([^"]+)"/g)].map((m) => m[1]);
  assert.deepEqual(ids, ["00", "01", "02", "03", "04", "05", "06"]);
  assert.match(src, /id: "05", title: "Coding Patterns"[^}]*link: "\/coding"/);
});

test("start page and study-track-selector source use no h4 directly under h2 sections", () => {
  const page = read("../src/app/start/page.tsx");
  const sel = read("../src/components/start/study-track-selector.tsx");
  assert.doesNotMatch(page, /<h4[\s>]/);
  assert.doesNotMatch(sel, /<h4[\s>]/);
  assert.match(sel, /<h2 className="text-2xl/);
});

test("start study plans expose all eight plans by timeline, GenAI, and topic", () => {
  const sel = read("../src/components/start/study-track-selector.tsx");
  for (const plan of [
    "1-week-plan",
    "1-month-plan",
    "60-day-plan",
    "90-day-plan",
    "genai-crash-track",
    "genai-deep-dive",
    "system-design-in-a-hurry",
    "topic-based-plan",
  ]) {
    assert.ok(sel.includes(`/resources/study-plans/${plan}`), plan);
  }
  assert.match(sel, /title: "GenAI"/);
  assert.match(sel, /title: "By topic"/);
  assert.match(sel, /Prefer a level-based path\?/);
  assert.match(sel, /href="\/learning-paths"/);
});

test("progress dashboard links to the separately tracked sections", () => {
  const src = read("../src/components/progress/ProgressDashboard.tsx");
  assert.match(src, /Tracked separately/);
  for (const l of ["Quizzes", "Flashcards", "Interview Mode"]) assert.ok(src.includes(`"${l}"`), l);
  assert.match(src, /interview step notes\/timers/);
});

const START = new URL("../out/start/index.html", import.meta.url);
test("exported /start has no heading-level skips and lists Section 05", { skip: !fs.existsSync(START) }, () => {
  const html = fs.readFileSync(START, "utf-8");
  assert.deepEqual(headingSkips(html), []);
  assert.match(html.replace(/<!-- -->/g, ""), /Section 05/);
});

const PROG = new URL("../out/progress/index.html", import.meta.url);
test("exported /progress carries the tracked-separately note", { skip: !fs.existsSync(PROG) }, () => {
  const html = fs.readFileSync(PROG, "utf-8");
  assert.match(html, /Tracked separately/);
  assert.match(html, /href="\/(?:computer-science-interview-prep\/)?quizzes\/?"/);
});
