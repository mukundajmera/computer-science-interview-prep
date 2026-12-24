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

const breadcrumbOf = (html) => (html.match(/<nav[^>]*aria-label="Breadcrumb"[\s\S]*?<\/nav>/) || [""])[0];
const breadcrumbLinks = (html) =>
  [...breadcrumbOf(html).matchAll(/<a [^>]*href="([^"]+)"[^>]*>([^<]*)</g)].map((m) => [m[1].slice(BASE.length), m[2]]);

test("every quiz answer page links previous, next answer, back to its quiz, and a linked breadcrumb", (t) => {
  if (!fs.existsSync(outDir)) return t.diagnostic("apps/portal/out not built; export check skipped.");
  const index = read("/quizzes");
  const order = [];
  for (const m of index.matchAll(/href="[^"]*\/quizzes\/([a-z0-9-]+)\/"/g)) {
    if (!order.includes(m[1])) order.push(m[1]);
  }
  const answers = order.filter((slug) => fs.existsSync(path.join(outDir, "reveal/quiz-answer", slug, "index.html")));
  assert.ok(answers.length >= 5, `only ${answers.length} quiz answer pages found`);
  answers.forEach((slug, i) => {
    const html = read(`/reveal/quiz-answer/${slug}`);
    assert.equal(anchorByLabel(html, "Previous answer: "), i > 0 ? `/reveal/quiz-answer/${answers[i - 1]}/` : null, `${slug} previous`);
    assert.equal(anchorByLabel(html, "Next answer: "), i < answers.length - 1 ? `/reveal/quiz-answer/${answers[i + 1]}/` : null, `${slug} next`);
    assert.ok(new RegExp(`<nav[^>]*aria-label="answer navigation"[\\s\\S]*?href="[^"]*/quizzes/${slug}/"[^>]*>Back to the `).test(html), `${slug} back to quiz`);
    const links = breadcrumbLinks(html).map((l) => l[0]);
    assert.ok(links.includes("/quizzes/") && links.includes(`/quizzes/${slug}/`), `${slug} breadcrumb links ${links.join(",")}`);
  });
});

test("every solution page links previous and next in its own track, back to its session, and a linked breadcrumb", (t) => {
  if (!fs.existsSync(outDir)) return t.diagnostic("apps/portal/out not built; export check skipped.");
  const index = read("/interview");
  const order = [];
  for (const m of index.matchAll(/href="[^"]*\/interview\/([a-z0-9-]+\/[a-z0-9-]+)\/"/g)) {
    if (!order.includes(m[1])) order.push(m[1]);
  }
  const tracks = new Map();
  for (const key of order) {
    const type = key.split("/")[0];
    if (!tracks.has(type)) tracks.set(type, []);
    tracks.get(type).push(key);
  }
  assert.ok(tracks.size >= 4 && order.length >= 10);
  for (const [type, keys] of tracks) {
    keys.forEach((key, i) => {
      const html = read(`/reveal/solution/${key}`);
      const prev = anchorByLabel(html, "Previous solution: ");
      const next = anchorByLabel(html, "Next solution: ");
      assert.equal(prev, i > 0 ? `/reveal/solution/${keys[i - 1]}/` : null, `${key} previous`);
      assert.equal(next, i < keys.length - 1 ? `/reveal/solution/${keys[i + 1]}/` : null, `${key} next`);
      for (const link of [prev, next]) {
        if (link) assert.ok(link.startsWith(`/reveal/solution/${type}/`), `${key} crosses tracks to ${link}`);
      }
      assert.ok(new RegExp(`<nav[^>]*aria-label="solution navigation"[\\s\\S]*?href="[^"]*/interview/${key}/"[^>]*>Back to the interview session<`).test(html), `${key} back to session`);
      const links = breadcrumbLinks(html).map((l) => l[0]);
      assert.ok(links.includes("/interview/") && links.includes(`/interview/${key}/`), `${key} breadcrumb links ${links.join(",")}`);
    });
  }
});

test("the reveal routes and the breadcrumb take their links from the nav helpers", () => {
  const quiz = fs.readFileSync(path.join(portalRoot, "src/app/reveal/quiz-answer/[quiz]/page.tsx"), "utf-8");
  assert.ok(/quizAnswerNav\(\s*listQuizEntries\(\),\s*params\.quiz\s*\)/.test(quiz));
  assert.ok(/<SiblingNav[\s\S]*kind="answer"[\s\S]*prev=\{nav\.prev\}[\s\S]*next=\{nav\.next\}[\s\S]*backHref=\{`\/quizzes\/\$\{params\.quiz\}`\}/.test(quiz));
  assert.ok(/<\/article>[\s\S]*<SiblingNav/.test(quiz), "SiblingNav must sit outside the data-reveal-content article");
  const sol = fs.readFileSync(path.join(portalRoot, "src/app/reveal/solution/[type]/[slug]/page.tsx"), "utf-8");
  assert.ok(/solutionNav\(\s*listInterviewProblems\(\),\s*problem\.type,\s*problem\.slug\s*\)/.test(sol));
  assert.ok(/<SiblingNav[\s\S]*kind="solution"[\s\S]*prev=\{nav\.prev\}[\s\S]*next=\{nav\.next\}[\s\S]*backHref=\{`\/interview\/\$\{problem\.type\}\/\$\{problem\.slug\}`\}/.test(sol));
  assert.ok(/<\/article>[\s\S]*<SiblingNav/.test(sol), "SiblingNav must sit outside the data-reveal-content article");
  const crumb = fs.readFileSync(path.join(portalRoot, "src/components/layout/Breadcrumb.tsx"), "utf-8");
  assert.ok(/buildCrumbs\(\s*pathname,\s*routeHrefs\s*\)/.test(crumb));
});

test("every resource page links previous, next and back within its own category, in category page order", (t) => {
  if (!fs.existsSync(outDir)) return t.diagnostic("apps/portal/out not built; export check skipped.");
  const categories = fs.readdirSync(path.join(outDir, "resources"), { withFileTypes: true }).filter((d) => d.isDirectory()).map((d) => d.name);
  assert.ok(categories.length >= 4, `only ${categories.length} resource categories`);
  let pages = 0;
  for (const cat of categories) {
    const index = read(`/resources/${cat}`);
    const order = [];
    for (const m of index.matchAll(new RegExp(`href="[^"]*/resources/${cat}/([a-z0-9-]+)/"`, "g"))) {
      if (!order.includes(m[1])) order.push(m[1]);
    }
    assert.ok(order.length >= 1, `${cat} lists no resources`);
    order.forEach((slug, i) => {
      pages += 1;
      const html = read(`/resources/${cat}/${slug}`);
      assert.equal(anchorByLabel(html, "Previous resource: "), i > 0 ? `/resources/${cat}/${order[i - 1]}/` : null, `${cat}/${slug} previous`);
      assert.equal(anchorByLabel(html, "Next resource: "), i < order.length - 1 ? `/resources/${cat}/${order[i + 1]}/` : null, `${cat}/${slug} next`);
      assert.ok(new RegExp(`<nav[^>]*aria-label="resource navigation"[\\s\\S]*?href="[^"]*/resources/${cat}/"[^>]*>Back to `).test(html), `${cat}/${slug} back link`);
    });
  }
  assert.ok(pages >= 40, `only ${pages} resource pages checked`);
});

test("every resource category page links previous and next category and back to all resources", (t) => {
  if (!fs.existsSync(outDir)) return t.diagnostic("apps/portal/out not built; export check skipped.");
  // The resources page does not link its categories; its section headings give the category order.
  const index = read("/resources");
  const headings = [...index.matchAll(/<h2[^>]*>([^<]*)</g)].map((m) => m[1].trim());
  const dirs = fs.readdirSync(path.join(outDir, "resources"), { withFileTypes: true }).filter((d) => d.isDirectory()).map((d) => d.name);
  const titleOf = (cat) => ((read(`/resources/${cat}`).match(/<h1[^>]*>([^<]*)</) || [])[1] || "").trim();
  const order = dirs.sort((a, b) => headings.indexOf(titleOf(a)) - headings.indexOf(titleOf(b)));
  for (const cat of order) assert.ok(headings.includes(titleOf(cat)), `${cat} has no section heading on /resources`);
  assert.ok(order.length >= 4);
  order.forEach((cat, i) => {
    const html = read(`/resources/${cat}`);
    assert.equal(anchorByLabel(html, "Previous category: "), i > 0 ? `/resources/${order[i - 1]}/` : null, `${cat} previous`);
    assert.equal(anchorByLabel(html, "Next category: "), i < order.length - 1 ? `/resources/${order[i + 1]}/` : null, `${cat} next`);
    assert.ok(/<nav[^>]*aria-label="category navigation"[\s\S]*?href="[^"]*\/resources\/"[^>]*>All resources</.test(html), `${cat} back link`);
  });
});

test("the resource routes take their links from resourceNav and categoryNav", () => {
  const detail = fs.readFileSync(path.join(portalRoot, "src/app/resources/[category]/[resource]/page.tsx"), "utf-8");
  assert.ok(/resourceNav\(\s*listResourceEntries\(\),\s*entry\.href\s*\)/.test(detail));
  assert.ok(/<SiblingNav[\s\S]*kind="resource"[\s\S]*prev=\{nav\.prev\}[\s\S]*next=\{nav\.next\}[\s\S]*backHref=\{`\/resources\/\$\{entry\.categorySlug\}`\}/.test(detail));
  const cat = fs.readFileSync(path.join(portalRoot, "src/app/resources/[category]/page.tsx"), "utf-8");
  assert.ok(/categoryNav\(\s*listResourceCategories\(\),\s*category\.slug\s*\)/.test(cat));
  assert.ok(/<SiblingNav[\s\S]*kind="category"[\s\S]*prev=\{nav\.prev\}[\s\S]*next=\{nav\.next\}[\s\S]*backHref="\/resources"/.test(cat));
});
import "./require-export.mjs";
