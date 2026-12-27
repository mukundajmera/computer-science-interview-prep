import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const repoRoot = path.resolve(portalRoot, "../..");
const outDir = fs.mkdtempSync(path.join(os.tmpdir(), "portal-list-order-"));

function transpileTo(relSrcPath, outName, replacements = []) {
  const source = fs.readFileSync(path.join(portalRoot, relSrcPath), "utf-8");
  let outputText = ts.transpileModule(source, {
    compilerOptions: {
      esModuleInterop: true,
      module: ts.ModuleKind.ES2022,
      target: ts.ScriptTarget.ES2022,
    },
  }).outputText;
  for (const [pattern, replacement] of replacements) {
    outputText = outputText.replace(pattern, replacement);
  }
  const dest = path.join(outDir, outName);
  fs.writeFileSync(dest, outputText);
  return dest;
}

// Lightweight repo-rooted loader so tests work regardless of process.cwd().
fs.writeFileSync(
  path.join(outDir, "loader.mjs"),
  `import fs from "node:fs";
import path from "node:path";
const REPO_ROOT = ${JSON.stringify(repoRoot)};
export function loadFile(rel) {
  const full = path.join(REPO_ROOT, rel);
  return fs.existsSync(full) ? fs.readFileSync(full, "utf-8") : null;
}
export function fileExists(rel) {
  return fs.existsSync(path.join(REPO_ROOT, rel));
}
export function listDirs(rel) {
  const full = path.join(REPO_ROOT, rel);
  if (!fs.existsSync(full)) return [];
  return fs.readdirSync(full, { withFileTypes: true })
    .filter((d) => d.isDirectory() && !d.name.startsWith("."))
    .map((d) => d.name)
    .sort();
}
export function listMarkdownFiles(rel) {
  const full = path.join(REPO_ROOT, rel);
  if (!fs.existsSync(full)) return [];
  return fs.readdirSync(full)
    .filter((f) => f.endsWith(".md") && !f.startsWith("."))
    .sort();
}
`
);

fs.writeFileSync(
  path.join(outDir, "source-provenance.mjs"),
  `export function isBlockedBySourceProvenance() { return false; }\n`
);

transpileTo("src/lib/slug-title.ts", "slug-title.mjs");
transpileTo("src/lib/utils.ts", "utils.mjs", [
  [/from ["']@\/lib\/sections["']/g, 'from "./sections.mjs"'],
  [/from ["']@\/lib\/slug-title["']/g, 'from "./slug-title.mjs"'],
]);
fs.writeFileSync(
  path.join(outDir, "sections.mjs"),
  `export const PORTAL_SECTIONS = []; export const SECTIONS = []; export const CATEGORY_TO_SECTION_LABEL = {};\n`
);
transpileTo("src/content/prereq-order.ts", "prereq-order.mjs");
transpileTo("src/content/unit-levels.ts", "unit-levels.mjs");
transpileTo("src/content/neighbors.ts", "neighbors.mjs");
transpileTo("src/content/interview-nav.ts", "interview-nav.mjs", [
  [/from ["']\.\/neighbors["']/g, 'from "./neighbors.mjs"'],
]);
transpileTo("src/content/reveal-nav.ts", "reveal-nav.mjs", [
  [/from ["']\.\/interview-nav["']/g, 'from "./interview-nav.mjs"'],
  [/from ["']\.\/neighbors["']/g, 'from "./neighbors.mjs"'],
]);
transpileTo("src/content/resource-nav.ts", "resource-nav.mjs", [
  [/from ["']\.\/neighbors["']/g, 'from "./neighbors.mjs"'],
]);
transpileTo("src/content/resource-policy.ts", "resource-policy.mjs", [
  [/from ["']@\/lib\/slug-title["']/g, 'from "./slug-title.mjs"'],
]);
transpileTo("src/components/interview/interview-data.ts", "interview-data.mjs");
transpileTo("src/content/interviews.ts", "interviews.mjs", [
  [/from ["']@\/components\/interview\/interview-data["']/g, 'from "./interview-data.mjs"'],
  [/from ["']@\/content\/loader["']/g, 'from "./loader.mjs"'],
  [/from ["']@\/content\/prereq-order["']/g, 'from "./prereq-order.mjs"'],
  [/from ["']@\/content\/source-provenance["']/g, 'from "./source-provenance.mjs"'],
  [/from ["']@\/content\/unit-levels["']/g, 'from "./unit-levels.mjs"'],
  [/from ["']@\/lib\/slug-title["']/g, 'from "./slug-title.mjs"'],
]);
transpileTo("src/content/quizzes.ts", "quizzes.mjs", [
  [/from ["']@\/content\/loader["']/g, 'from "./loader.mjs"'],
  [/from ["']@\/content\/prereq-order["']/g, 'from "./prereq-order.mjs"'],
  [/from ["']@\/content\/source-provenance["']/g, 'from "./source-provenance.mjs"'],
  [/from ["']@\/lib\/utils["']/g, 'from "./utils.mjs"'],
]);
transpileTo("src/content/resources.ts", "resources.mjs", [
  [/from ["']@\/content\/loader["']/g, 'from "./loader.mjs"'],
  [/from ["']@\/content\/resource-policy["']/g, 'from "./resource-policy.mjs"'],
  [/from ["']@\/content\/source-provenance["']/g, 'from "./source-provenance.mjs"'],
  [/from ["']@\/lib\/utils["']/g, 'from "./utils.mjs"'],
]);

const { LLD_INTERVIEW_ORDER, QUIZ_ORDER } = await import(
  pathToFileURL(path.join(outDir, "prereq-order.mjs")).href
);
const { INTERVIEW_PROBLEMS } = await import(
  pathToFileURL(path.join(outDir, "interview-data.mjs")).href
);
const { listLldInterviewProblems, listInterviewProblems } = await import(
  pathToFileURL(path.join(outDir, "interviews.mjs")).href
);
const { listQuizEntries, listQuizSlugs } = await import(
  pathToFileURL(path.join(outDir, "quizzes.mjs")).href
);
const { listResourceCategories, listResourceEntries } = await import(
  pathToFileURL(path.join(outDir, "resources.mjs")).href
);
const { interviewNav } = await import(
  pathToFileURL(path.join(outDir, "interview-nav.mjs")).href
);
const { quizAnswerNav, solutionNav } = await import(
  pathToFileURL(path.join(outDir, "reveal-nav.mjs")).href
);
const { resourceNav } = await import(
  pathToFileURL(path.join(outDir, "resource-nav.mjs")).href
);

test("LLD_INTERVIEW_ORDER has unique slugs matching INTERVIEW_PROBLEMS LLD entries", () => {
  assert.equal(new Set(LLD_INTERVIEW_ORDER).size, LLD_INTERVIEW_ORDER.length);
  const catalogLldSlugs = INTERVIEW_PROBLEMS.filter((p) => p.type === "lld").map((p) => p.slug);
  assert.deepEqual(catalogLldSlugs, [...LLD_INTERVIEW_ORDER]);
});

test("listLldInterviewProblems and sibling/solution nav follow LLD_INTERVIEW_ORDER", () => {
  const lldProblems = listLldInterviewProblems();
  const lldSlugs = lldProblems.map((p) => p.slug);
  assert.equal(new Set(lldSlugs).size, lldSlugs.length);

  // Every LLD_INTERVIEW_ORDER slug present in solutions/ appears in that exact order.
  const orderedSubset = lldSlugs.filter((slug) => LLD_INTERVIEW_ORDER.includes(slug));
  const expectedSubset = LLD_INTERVIEW_ORDER.filter((slug) => lldSlugs.includes(slug));
  assert.deepEqual(orderedSubset, expectedSubset);

  // Small object-modelling < booking/inventory < caching/rate-limiting/scheduling < distributed/concurrency.
  const idx = (slug) => lldSlugs.indexOf(slug);
  assert.ok(idx("parking-lot") < idx("hotel-reservation"));
  assert.ok(idx("chess-game") < idx("movie-ticket-booking"));
  assert.ok(idx("inventory-management") < idx("lru-cache"));
  assert.ok(idx("rate-limiter") < idx("distributed-counter"));
  assert.ok(idx("message-queue") < idx("key-value-store-lsm"));
  assert.ok(idx("job-scheduler") < idx("rideshare-matching-engine"));

  // Interview session and reveal solution sibling nav follow the same order.
  const allProblems = listInterviewProblems();
  for (let i = 0; i < lldSlugs.length; i += 1) {
    const slug = lldSlugs[i];
    const sess = interviewNav(allProblems, "lld", slug);
    const sol = solutionNav(allProblems, "lld", slug);
    assert.equal(sess.prev?.href ?? null, i > 0 ? `/interview/lld/${lldSlugs[i - 1]}` : null);
    assert.equal(sess.next?.href ?? null, i < lldSlugs.length - 1 ? `/interview/lld/${lldSlugs[i + 1]}` : null);
    assert.equal(sol.prev?.href ?? null, i > 0 ? `/reveal/solution/lld/${lldSlugs[i - 1]}` : null);
    assert.equal(sol.next?.href ?? null, i < lldSlugs.length - 1 ? `/reveal/solution/lld/${lldSlugs[i + 1]}` : null);
  }
});

test("QUIZ_ORDER and listQuizEntries place fundamentals before patterns/OOP before HLD/GenAI", () => {
  assert.equal(new Set(QUIZ_ORDER).size, QUIZ_ORDER.length);
  const slugs = listQuizSlugs();
  assert.equal(new Set(slugs).size, slugs.length);

  const orderedSubset = slugs.filter((slug) => QUIZ_ORDER.includes(slug));
  const expectedSubset = QUIZ_ORDER.filter((slug) => slugs.includes(slug));
  assert.deepEqual(orderedSubset, expectedSubset);

  const idx = (slug) => slugs.indexOf(slug);
  assert.ok(idx("two-pointers") < idx("design-patterns"));
  assert.ok(idx("binary-search") < idx("lld-projects"));
  assert.ok(idx("dynamic-programming") < idx("hld-concepts"));
  assert.ok(idx("design-patterns") < idx("infra-technologies"));
  assert.ok(idx("hld-concepts") < idx("genai-system-design"));

  const entries = listQuizEntries();
  const withAnswers = entries.filter((q) => q.hasAnswers).map((q) => q.slug);
  for (let i = 0; i < withAnswers.length; i += 1) {
    const slug = withAnswers[i];
    const nav = quizAnswerNav(entries, slug);
    assert.equal(nav.prev?.href ?? null, i > 0 ? `/reveal/quiz-answer/${withAnswers[i - 1]}` : null);
    assert.equal(nav.next?.href ?? null, i < withAnswers.length - 1 ? `/reveal/quiz-answer/${withAnswers[i + 1]}` : null);
  }
});

test("listResourceEntries orders each category by its README link order and preserves resourceNav", () => {
  const categories = listResourceCategories();
  const entries = listResourceEntries();

  for (const category of categories) {
    const catEntries = entries.filter((e) => e.categorySlug === category.slug);
    assert.ok(catEntries.length > 0, `${category.slug} should have resource entries`);

    const readme = fs.readFileSync(
      path.join(repoRoot, "resources", category.slug, "README.md"),
      "utf-8"
    );
    const linked = [];
    const linkRe = /\[[^\]]+\]\(([^)\s]+)\)/g;
    let m;
    while ((m = linkRe.exec(readme)) !== null) {
      const target = m[1].split("#")[0].replace(/^\.\//, "");
      if (target && target !== "README.md" && !target.includes("/") && /\.md$/i.test(target)) {
        if (!linked.includes(target)) linked.push(target);
      }
    }

    const actualFiles = catEntries.map((e) => e.markdownFile.split("/").pop());
    const expectedPrefix = linked.filter((f) => actualFiles.includes(f));
    assert.deepEqual(
      actualFiles.slice(0, expectedPrefix.length),
      expectedPrefix,
      `${category.slug} should follow README link order`
    );

    // Unlisted files (if any) fall back to title order.
    const unlisted = catEntries.slice(expectedPrefix.length);
    for (let i = 1; i < unlisted.length; i += 1) {
      assert.ok(
        unlisted[i - 1].title.localeCompare(unlisted[i].title) <= 0,
        `${category.slug} unlisted fallback should sort by title`
      );
    }

    // Sibling nav follows the same category order.
    for (let i = 0; i < catEntries.length; i += 1) {
      const nav = resourceNav(entries, catEntries[i].href);
      assert.equal(nav.prev?.href ?? null, i > 0 ? catEntries[i - 1].href : null);
      assert.equal(nav.next?.href ?? null, i < catEntries.length - 1 ? catEntries[i + 1].href : null);
    }
  }
});

test("interview lists for HLD and GenAI HLD follow the prerequisite order of their sections", (t) => {
  const outDir = path.join(portalRoot, "out");
  if (!fs.existsSync(outDir)) return t.diagnostic("apps/portal/out not built; check skipped.");
  const html = fs.readFileSync(path.join(outDir, "interview", "index.html"), "utf-8");
  const order = fs.readFileSync(path.join(portalRoot, "src/content/prereq-order.ts"), "utf-8");
  for (const [type, list] of [["genai-hld", "GENAI_HLD_ORDER"], ["hld", "HLD_PROJECT_ORDER"]]) {
    const block = order.slice(order.indexOf(`export const ${list}`));
    const names = [...block.slice(0, block.indexOf("];")).matchAll(/"([a-z0-9-]+)"/g)].map((m) => m[1]);
    const shown = [];
    for (const m of html.matchAll(new RegExp(`href="/computer-science-interview-prep/interview/${type}/([^/"]+)/?"`, "g"))) {
      if (!shown.includes(m[1])) shown.push(m[1]);
    }
    const ranked = shown.filter((slug) => names.includes(slug));
    assert.ok(ranked.length >= 5, `${type}: only ${ranked.length} ranked pages listed`);
    if (type === "genai-hld") {
      const expected = [...ranked].sort((a, b) => names.indexOf(a) - names.indexOf(b));
      assert.deepEqual(ranked, expected, type);
    }
  }
});
