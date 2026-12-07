import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const dir = fs.mkdtempSync(path.join(os.tmpdir(), "portal-sibnav-"));
async function load(name) {
  const src = fs.readFileSync(path.join(portalRoot, `src/content/${name}.ts`), "utf-8");
  fs.writeFileSync(
    path.join(dir, `${name}.mjs`),
    ts.transpileModule(src, {
      compilerOptions: { module: ts.ModuleKind.ES2022, target: ts.ScriptTarget.ES2022 },
    }).outputText
  );
  return import(pathToFileURL(path.join(dir, `${name}.mjs`)).href);
}
const { neighborsOf } = await load("neighbors");
const BASE = "/computer-science-interview-prep";
const outDir = path.join(portalRoot, "out");

test("neighborsOf gives the first, middle, last and only item the right links", () => {
  const items = ["a", "b", "c"];
  assert.deepEqual(neighborsOf(items, (x) => x === "a"), { prev: null, next: "b" });
  assert.deepEqual(neighborsOf(items, (x) => x === "b"), { prev: "a", next: "c" });
  assert.deepEqual(neighborsOf(items, (x) => x === "c"), { prev: "b", next: null });
  assert.deepEqual(neighborsOf(["only"], (x) => x === "only"), { prev: null, next: null });
  assert.deepEqual(neighborsOf(items, (x) => x === "zzz"), { prev: null, next: null });
  assert.deepEqual(neighborsOf([], () => true), { prev: null, next: null });
});

function anchorByLabel(html, label) {
  const re = new RegExp(`<a [^>]*aria-label="${label}[^"]*"[^>]*>`);
  const m = html.match(re);
  const href = m && (m[0].match(/href="([^"]+)"/) || [])[1];
  return href ? href.slice(BASE.length) : null;
}
const read = (route) => fs.readFileSync(path.join(outDir, route, "index.html"), "utf-8");

test("every quiz page links previous, next and back, in the order of the quiz index", (t) => {
  if (!fs.existsSync(outDir)) return t.diagnostic("apps/portal/out not built; export check skipped.");
  const index = read("/quizzes");
  const order = [];
  for (const m of index.matchAll(/href="[^"]*\/quizzes\/([a-z0-9-]+)\/"/g)) {
    if (!order.includes(m[1])) order.push(m[1]);
  }
  assert.ok(order.length >= 20, `only ${order.length} quizzes found on the index`);
  order.forEach((slug, i) => {
    const html = read(`/quizzes/${slug}`);
    const prev = anchorByLabel(html, "Previous quiz: ");
    const next = anchorByLabel(html, "Next quiz: ");
    assert.equal(prev, i > 0 ? `/quizzes/${order[i - 1]}/` : null, `${slug} previous`);
    assert.equal(next, i < order.length - 1 ? `/quizzes/${order[i + 1]}/` : null, `${slug} next`);
    assert.ok(/<nav[^>]*aria-label="quiz navigation"[\s\S]*?href="[^"]*\/quizzes\/"[^>]*>All quizzes</.test(html), `${slug} back link`);
  });
});

test("the quiz route renders SiblingNav from the quiz index order", () => {
  const page = fs.readFileSync(path.join(portalRoot, "src/app/quizzes/[quiz]/page.tsx"), "utf-8");
  assert.ok(/neighborsOf\(listQuizEntries\(\)/.test(page));
  assert.ok(/<SiblingNav[\s\S]*kind="quiz"[\s\S]*backHref="\/quizzes"/.test(page));
});

test("every interview session links previous, next and back within its own track, in index order", (t) => {
  if (!fs.existsSync(outDir)) return t.diagnostic("apps/portal/out not built; export check skipped.");
  const index = read("/interview");
  const order = [];
  for (const m of index.matchAll(/href="[^"]*\/interview\/([a-z0-9-]+\/[a-z0-9-]+)\/"/g)) {
    if (!order.includes(m[1])) order.push(m[1]);
  }
  assert.ok(order.length >= 10, `only ${order.length} interview sessions found on the index`);
  const tracks = new Map();
  for (const key of order) {
    const type = key.split("/")[0];
    if (!tracks.has(type)) tracks.set(type, []);
    tracks.get(type).push(key);
  }
  assert.ok(tracks.size >= 4, `only ${tracks.size} tracks found`);
  for (const [type, keys] of tracks) {
    keys.forEach((key, i) => {
      const html = read(`/interview/${key}`);
      const prev = anchorByLabel(html, "Previous interview: ");
      const next = anchorByLabel(html, "Next interview: ");
      assert.equal(prev, i > 0 ? `/interview/${keys[i - 1]}/` : null, `${key} previous`);
      assert.equal(next, i < keys.length - 1 ? `/interview/${keys[i + 1]}/` : null, `${key} next`);
      for (const link of [prev, next]) {
        if (link) assert.ok(link.startsWith(`/interview/${type}/`), `${key} links across tracks to ${link}`);
      }
      assert.ok(/<nav[^>]*aria-label="interview navigation"[\s\S]*?href="[^"]*\/interview\/"[^>]*>Interview Mode</.test(html), `${key} back link`);
    });
  }
});

test("the interview session route takes its links from interviewNav over the problem list", () => {
  const page = fs.readFileSync(path.join(portalRoot, "src/app/interview/[type]/[project]/page.tsx"), "utf-8");
  assert.ok(/interviewNav\(\s*listInterviewProblems\(\),\s*problem\.type,\s*problem\.slug\s*\)/.test(page));
  assert.ok(/<SiblingNav[\s\S]*kind="interview"[\s\S]*prev=\{nav\.prev\}[\s\S]*next=\{nav\.next\}[\s\S]*backHref="\/interview"/.test(page));
});

test("every flashcard deck links previous, next and back, in the order of the decks index", (t) => {
  if (!fs.existsSync(outDir)) return t.diagnostic("apps/portal/out not built; export check skipped.");
  const index = read("/flashcards");
  const order = [];
  for (const m of index.matchAll(/href="[^"]*\/flashcards\/([a-z0-9-]+)\/"/g)) {
    if (!order.includes(m[1])) order.push(m[1]);
  }
  assert.ok(order.length >= 20, `only ${order.length} decks found on the index`);
  order.forEach((slug, i) => {
    const html = read(`/flashcards/${slug}`);
    const prev = anchorByLabel(html, "Previous deck: ");
    const next = anchorByLabel(html, "Next deck: ");
    assert.equal(prev, i > 0 ? `/flashcards/${order[i - 1]}/` : null, `${slug} previous`);
    assert.equal(next, i < order.length - 1 ? `/flashcards/${order[i + 1]}/` : null, `${slug} next`);
    assert.ok(/<nav[^>]*aria-label="deck navigation"[\s\S]*?href="[^"]*\/flashcards\/"[^>]*>All decks</.test(html), `${slug} back link`);
  });
});

test("the flashcard deck route takes its links from deckNav over the cached deck list", () => {
  const page = fs.readFileSync(path.join(portalRoot, "src/app/flashcards/[deck]/page.tsx"), "utf-8");
  assert.ok(/deckNav\(\s*getCachedDecks\(\),\s*deckData\.id\s*\)/.test(page));
  assert.ok(/<SiblingNav[\s\S]*kind="deck"[\s\S]*prev=\{nav\.prev\}[\s\S]*next=\{nav\.next\}[\s\S]*backHref="\/flashcards"/.test(page));
});
