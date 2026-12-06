import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");

async function importModule(name) {
  const outDir = fs.mkdtempSync(path.join(os.tmpdir(), "portal-order-"));
  const source = fs.readFileSync(path.join(portalRoot, `src/content/${name}.ts`), "utf-8");
  const out = ts.transpileModule(source, {
    compilerOptions: {
      esModuleInterop: true,
      module: ts.ModuleKind.ES2022,
      target: ts.ScriptTarget.ES2022,
    },
  });
  fs.writeFileSync(path.join(outDir, `${name}.mjs`), out.outputText);
  return import(pathToFileURL(path.join(outDir, `${name}.mjs`)).href);
}

const { orderByLevel } = await importModule("unit-order");
const levels = await importModule("unit-levels");

const item = (id, difficulty, group) => ({ id, difficulty, group });
const ids = (list) => list.map((entry) => entry.id);

test("orderByLevel puts beginner first, then intermediate, then advanced", () => {
  const out = orderByLevel([
    item("a", "advanced"),
    item("b", "beginner"),
    item("c", "intermediate"),
    item("d", "beginner"),
  ]);
  assert.deepEqual(ids(out), ["b", "d", "c", "a"]);
});

test("orderByLevel keeps the incoming order inside one level and does not mutate its input", () => {
  const input = [
    item("z", "intermediate"),
    item("m", "intermediate"),
    item("a", "intermediate"),
  ];
  const copy = [...input];
  assert.deepEqual(ids(orderByLevel(input)), ["z", "m", "a"]);
  assert.deepEqual(input, copy);
  assert.deepEqual(orderByLevel([]), []);
});

test("orderByLevel keeps groups together in first-appearance order and sorts inside each", () => {
  const out = orderByLevel(
    [
      item("x1", "advanced", "x"),
      item("y1", "advanced", "y"),
      item("x2", "beginner", "x"),
      item("y2", "beginner", "y"),
      item("x3", "intermediate", "x"),
    ],
    (entry) => entry.group
  );
  assert.deepEqual(ids(out), ["x2", "x3", "x1", "y2", "y1"]);
});

test("the registry orders every section with orderByLevel", () => {
  const registry = fs.readFileSync(path.join(portalRoot, "src/content/registry.ts"), "utf-8");
  for (const call of [
    "genaiConcepts: orderExplicit(genaiConcepts, folderOf, GENAI_CONCEPT_ORDER)",
    "genaiLLD: orderByLevel(genaiLLD)",
    "genaiHLD: orderByLevel(genaiHLD)",
    "caseStudies: orderExplicit(caseStudies, folderOf, CASE_STUDY_ORDER)",
  ]) {
    assert.ok(registry.includes(call), call);
  }
  assert.ok(
    /theory: orderByLevel\(\s*theory,\s*\(item\) => item\.topicArea,\s*\(item\) => theoryRank\(item\.href\.replace\("\/theory\/", ""\)\)\s*\)/.test(
      registry
    )
  );
  assert.ok(
    /codingTopics: orderByLevel\(\s*codingTopics,\s*\(\) => "",\s*\(item\) => codingRank\(item\.topic\)\s*\)/.test(
      registry
    )
  );
  assert.ok(
    /lldProjects: orderByLevel\(\s*lldProjects,\s*\(\) => "",\s*\(item\) => lldRank\(folderOf\(item\)\)\s*\)/.test(
      registry
    )
  );
  assert.ok(
    /hldProjects: orderByLevel\(\s*hldProjects,\s*\(\) => "",\s*\(item\) => hldProjectRank\(folderOf\(item\)\)\s*\)/.test(
      registry
    )
  );
  assert.ok(
    /hldConcepts: orderByLevel\(\s*hldConcepts,\s*\(\) => "",\s*\(item\) => hldConceptRank\(folderOf\(item\)\)\s*\)/.test(
      registry
    )
  );
  assert.ok(
    /patterns: orderByLevel\(\s*patterns,\s*\(item\) => item\.patternCategory,\s*\(item\) => patternRank\(item\.fsPath\)\s*\)/.test(
      registry
    )
  );
});

test("orderByLevel breaks ties inside a level with the editorial rank, never across levels", () => {
  const rank = { a: 3, b: 1, c: 2, d: 0 };
  const out = orderByLevel(
    [item("a", "beginner"), item("b", "intermediate"), item("c", "intermediate"), item("d", "advanced")],
    undefined,
    (entry) => rank[entry.id]
  );
  assert.deepEqual(ids(out), ["a", "b", "c", "d"]);
  const tie = orderByLevel(
    [item("x", "intermediate"), item("y", "intermediate"), item("z", "intermediate")],
    undefined,
    (entry) => ({ x: 1, y: 0, z: 1 })[entry.id]
  );
  assert.deepEqual(ids(tie), ["y", "x", "z"]);
});

// --- exported pages: every previous/next chain climbs in level ---------------

const PREREQ_ORDERED = ["/genai/concepts/", "/case-studies/"];
const RANK = { beginner: 0, intermediate: 1, advanced: 2 };
const BASE = "/computer-science-interview-prep";

function routeLevels() {
  const map = new Map();
  const add = (prefix, table, mapKey = (key) => key) => {
    for (const [key, level] of Object.entries(table)) {
      map.set(`${prefix}/${mapKey(key)}/`, level);
    }
  };
  add("/lld", levels.LLD_PROJECT_LEVELS);
  add("/hld", levels.HLD_PROJECT_LEVELS);
  add("/theory", levels.THEORY_LEVELS);
  add("/patterns", levels.PATTERN_LEVELS);
  add("/hld-concepts", levels.HLD_CONCEPT_LEVELS);
  add("/genai/concepts", levels.GENAI_CONCEPT_LEVELS);
  add("/genai/lld", levels.GENAI_LLD_LEVELS);
  add("/genai/hld", levels.GENAI_HLD_LEVELS);
  add("/coding", levels.CODING_TOPIC_LEVELS);
  add("/case-studies", levels.CASE_STUDY_LEVELS);
  // Folders the registry lists although they are not lessons (fix-plan step 8
  // removes them). They fall back to "intermediate" or keep today's level.
  map.set("/hld/tools/", "intermediate");
  return map;
}

// A page without a content id prints no previous/next block at all.
const NO_BACK_LINK = new Set(["/case-studies/diagrams/", "/hld/tools/"]);

function neighbors(html) {
  const found = { prev: null, next: null };
  for (const link of html.matchAll(/<a [^>]*aria-label="(Previous|Next) article: [^"]*"[^>]*>/g)) {
    const href = (link[0].match(/href="([^"]+)"/) || [])[1];
    if (!href) continue;
    found[link[1] === "Previous" ? "prev" : "next"] = href.startsWith(BASE)
      ? href.slice(BASE.length)
      : href;
  }
  return found;
}

test("on every exported page the previous link is not harder and the next link is not easier", (t) => {
  const outDir = path.join(portalRoot, "out");
  if (!fs.existsSync(outDir)) {
    t.diagnostic("apps/portal/out not built, so the exported order check did not run.");
    return;
  }
  const level = routeLevels();
  const bad = [];
  let links = 0;
  for (const [route, own] of level) {
    const file = path.join(outDir, route, "index.html");
    if (!fs.existsSync(file)) continue;
    const { prev, next } = neighbors(fs.readFileSync(file, "utf-8"));
    for (const [kind, target] of [["prev", prev], ["next", next]]) {
      if (!target) continue;
      links += 1;
      const other = level.get(target);
      if (other === undefined) {
        bad.push(`${route} ${kind} ${target}: not a known page`);
      } else if (PREREQ_ORDERED.some((prefix) => route.startsWith(prefix))) {
        // Case studies and GenAI concepts follow the audit's explicit order, which
        // is checked in site-prereq-order.test.mjs, not the level order.
      } else if (kind === "prev" ? RANK[other] > RANK[own] : RANK[other] < RANK[own]) {
        bad.push(`${route} (${own}) ${kind} ${target} (${other})`);
      }
    }
    if (next && !NO_BACK_LINK.has(next)) {
      const back = neighbors(
        fs.readFileSync(path.join(outDir, next, "index.html"), "utf-8")
      ).prev;
      if (back !== route) bad.push(`${route} next ${next} does not link back (${back})`);
    }
  }
  assert.ok(links > 300, `only ${links} previous/next links found`);
  assert.deepEqual(bad, []);
});

test("section index lists follow the learning order", (t) => {
  const outDir = path.join(portalRoot, "out");
  if (!fs.existsSync(outDir)) {
    t.diagnostic("apps/portal/out not built, so the exported list check did not run.");
    return;
  }
  const level = routeLevels();
  const wrong = [];
  for (const section of ["lld", "hld", "hld-concepts"]) {
    const html = fs.readFileSync(path.join(outDir, section, "index.html"), "utf-8");
    const hrefs = [...html.matchAll(new RegExp(`href="${BASE}(/${section}/[^"/]+/)"`, "g"))].map(
      (match) => match[1]
    );
    const seen = [];
    for (const href of hrefs) if (!seen.includes(href) && level.has(href)) seen.push(href);
    assert.ok(seen.length > 20, `${section}: only ${seen.length} listed pages`);
    for (let i = 1; i < seen.length; i += 1) {
      if (RANK[level.get(seen[i])] < RANK[level.get(seen[i - 1])]) {
        wrong.push(`${section}: ${seen[i - 1]} before ${seen[i]}`);
      }
    }
  }
  assert.deepEqual(wrong, []);
});
