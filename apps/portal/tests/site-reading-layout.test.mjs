import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

function readSource(relativePath) {
  return fs.readFileSync(fileURLToPath(new URL(relativePath, import.meta.url)), "utf-8");
}

// The heading pass is dependency-free, so transpiling the single file is enough
// to exercise the real implementation instead of a copy of it.
async function importTypeScriptModule(relativePath) {
  const outputRoot = fs.mkdtempSync(path.join(os.tmpdir(), "portal-reading-layout-test-"));
  const modulePath = fileURLToPath(new URL(relativePath, import.meta.url));
  const transpiled = ts.transpileModule(fs.readFileSync(modulePath, "utf-8"), {
    compilerOptions: {
      esModuleInterop: true,
      module: ts.ModuleKind.ES2022,
      target: ts.ScriptTarget.ES2022,
    },
  });
  const outputPath = path.join(
    outputRoot,
    path.basename(relativePath).replace(/\.ts$/, ".mjs")
  );
  fs.writeFileSync(outputPath, transpiled.outputText);
  return import(pathToFileURL(outputPath).href);
}

const {
  buildArticleOutline,
  buildTocGroups,
  demoteHeadings,
  selectTocHeadings,
  slugifyHeading,
  headingPlainText,
  MIN_TOC_HEADINGS,
} = await importTypeScriptModule("../src/content/heading-anchors.ts");

test("heading ids are slugs of the heading text", () => {
  assert.equal(slugifyHeading("Trade-offs and Costs"), "trade-offs-and-costs");
  assert.equal(slugifyHeading("Consistent Hashing"), "consistent-hashing");
  assert.equal(slugifyHeading("Cache & Invalidation"), "cache-invalidation");
  assert.equal(slugifyHeading("C++ vs Java collections"), "c-vs-java-collections");
  assert.equal(slugifyHeading("1. Two Pointers"), "1-two-pointers");
  assert.equal(slugifyHeading("Don't repeat state"), "dont-repeat-state");
  assert.equal(slugifyHeading("📊 Scoring Rubric"), "scoring-rubric");
  assert.equal(slugifyHeading("— — —"), "");
  assert.equal(headingPlainText("Use <code>HashMap</code> &amp; tiers"), "Use HashMap & tiers");
});

test("ids are unique across every section of a page, in document order", () => {
  const outline = buildArticleOutline(
    [
      { label: "Problem", html: "<h2>Overview</h2><h3>Constraints</h3>" },
      { label: "Design", html: "<h2>Overview</h2><h2>Trade-offs</h2>" },
    ],
    [{ label: "Rubric", html: "<h2>Overview</h2>" }]
  );

  assert.deepEqual(
    outline.headings.map((heading) => heading.id),
    ["overview", "constraints", "overview-1", "trade-offs", "overview-2"]
  );
  assert.deepEqual(
    outline.headings.map((heading) => heading.level),
    [3, 4, 3, 3, 3]
  );
  assert.deepEqual(
    outline.headings.map((heading) => heading.text),
    ["Overview", "Constraints", "Overview", "Trade-offs", "Overview"]
  );
});

test("each heading carries an anchor link to its own id", () => {
  const outline = buildArticleOutline([{ html: "<h3>Sharding strategy</h3>" }]);

  assert.equal(
    outline.sections[0].html,
    '<h4 id="sharding-strategy">Sharding strategy' +
      '<a class="heading-anchor" href="#sharding-strategy" aria-label="Link to this section">#</a>' +
      "</h4>"
  );
});

test("every Markdown heading is demoted one level so the page keeps one h1", () => {
  const outline = buildArticleOutline([
    { label: "Problem", html: "<h1>Title</h1><h2>A</h2><h3>B</h3><h4>C</h4><h5>D</h5><h6>E</h6>" },
    { label: "Design", html: "<h1>Second title</h1>" },
  ]);
  const html = outline.sections.map((section) => section.html).join("");

  assert.doesNotMatch(html, /<h1/);
  assert.deepEqual(
    outline.headings.map((heading) => heading.level),
    [2, 3, 4, 5, 6, 6, 2]
  );
  assert.match(html, /<h2 id="title">Title/);
  assert.match(html, /<h6 id="d">D/);
  assert.match(html, /<h6 id="e">E/);
});

test("buildArticleOutline({ demote: false }) adds ids without shifting heading levels", () => {
  const outline = buildArticleOutline(
    [{ html: "<h1>Title</h1><h2>Section</h2>" }],
    [],
    { demote: false }
  );
  assert.deepEqual(
    outline.headings.map((heading) => heading.level),
    [1, 2]
  );
  assert.match(outline.sections[0].html, /<h1 id="title">Title/);
  assert.match(outline.sections[0].html, /<h2 id="section">Section/);
});

test("demoteHeadings moves h1-h6 down one level and leaves other tags alone", () => {
  assert.equal(
    demoteHeadings('<h1 id="a">T</h1><h2>U</h2><h5 class="x">V</h5><h6>W</h6><header>H</header><hr><p>h1</p>'),
    '<h2 id="a">T</h2><h3>U</h3><h6 class="x">V</h6><h6>W</h6><header>H</header><hr><p>h1</p>'
  );
});

test("pages that render Markdown outside the article outline demote its headings", () => {
  for (const file of [
    "../src/app/coding/page.tsx",
    "../src/app/resources/[category]/[resource]/page.tsx",
  ]) {
    const source = readSource(file);
    assert.match(source, /(?:demoteHeadings|buildArticleOutline)\(/, file);
    assert.equal((source.match(/<h1\b/g) || []).length <= 1, true, file);
  }
});

test("the pass is idempotent, so re-rendering cannot duplicate ids", () => {
  const once = buildArticleOutline([{ html: "<h2>Rate limits</h2><table><tr><td>1</td></tr></table>" }]);
  const twice = buildArticleOutline(once.sections);

  assert.deepEqual(twice.sections[0].html, once.sections[0].html);
  assert.deepEqual(twice.headings, []);
});

test("wide tables get their own scrolling box", () => {
  const outline = buildArticleOutline([
    { html: "<p>intro</p><table><thead><tr><th>a</th></tr></thead></table><p>outro</p>" },
  ]);

  assert.equal(
    outline.sections[0].html,
    '<p>intro</p><div class="table-scroll"><table><thead><tr><th>a</th></tr></thead></table></div><p>outro</p>'
  );
});

test("the contents list offers the Markdown ## and ### headings (h3, h4) and needs three of them", () => {
  const outline = buildArticleOutline([
    { html: "<h1>Title</h1><h2>One</h2><h3>Two</h3><h4>Three</h4>" },
  ]);
  const toc = selectTocHeadings(outline.headings);

  assert.equal(MIN_TOC_HEADINGS, 3);
  assert.deepEqual(toc.map((heading) => heading.text), ["One", "Two"]);
});

test("buildTocGroups emits document entries, Diagrams and Code with grouped headings", () => {
  const outline = buildArticleOutline(
    [
      { label: "Problem", html: "<h2>Problem</h2><h3>Constraints</h3>" },
      { label: "Design", html: "<h2>Architecture</h2>" },
    ],
    [{ label: "Rubric", html: "<h2>Scoring</h2>" }],
    { reservedIds: ["page-diagrams", "code"] }
  );
  const groups = buildTocGroups(outline, { hasDiagrams: true, hasCode: true });

  assert.deepEqual(
    groups.map((g) => ({ id: g.id, text: g.text, items: g.items.map((i) => i.id) })),
    [
      { id: "problem", text: "Problem", items: ["problem-1", "constraints"] },
      { id: "design", text: "Design", items: ["architecture"] },
      { id: "rubric", text: "Rubric", items: ["scoring"] },
      { id: "page-diagrams", text: "Diagrams", items: [] },
      { id: "code", text: "Code", items: [] },
    ]
  );
});

test("the reading measure, type scale and anchor styles are in place", () => {
  const renderer = readSource("../src/components/content/MarkdownRenderer.tsx");
  assert.match(renderer, /max-w-\[70ch\]/);
  assert.doesNotMatch(renderer, /max-w-none/);

  const css = readSource("../src/app/globals.css");
  const proseBlock = css.match(/\.prose\s*\{([^}]*)\}/);
  assert.ok(proseBlock, "missing .prose block");
  const size = proseBlock[1].match(/font-size:\s*([0-9.]+)rem/);
  assert.ok(size, ".prose sets no font-size");
  const px = Number(size[1]) * 16;
  assert.ok(px >= 17 && px <= 18, `prose body is ${px}px, expected 17-18px`);
  const leading = proseBlock[1].match(/line-height:\s*([0-9.]+)\s*;/);
  assert.ok(leading, ".prose sets no line-height");
  assert.ok(Number(leading[1]) >= 1.65, `line-height ${leading[1]} is under 1.65`);

  assert.match(css, /\.heading-anchor\s*\{[^}]*color:\s*var\(--muted\)/);
  assert.match(css, /#code,[\s\S]*#page-diagrams[\s\S]*scroll-margin-top:\s*5rem/);
  assert.match(css, /\.table-scroll\s*\{[^}]*overflow-x:\s*auto/);
});

test("article pages wire the outline, contents rail and prev/next together", () => {
  const page = readSource("../src/components/content/ContentArticlePage.tsx");
  assert.match(page, /buildArticleOutline\(sections, moreSections/);
  assert.match(page, /buildTocGroups\(outline/);
  assert.match(page, /tocEntryCount >= MIN_TOC_HEADINGS/);
  assert.match(page, /<Toc groups=\{tocGroups\} \/>/);
  assert.match(page, /<PrevNext contentId=\{contentId\} \/>/);
  assert.match(page, /lg:flex/);

  const toc = readSource("../src/components/content/Toc.tsx");
  assert.match(toc, /^"use client";/);
  assert.match(toc, /new IntersectionObserver/);
  assert.match(toc, /observer\.disconnect\(\)/);
  assert.match(toc, /hidden lg:block/);
  assert.match(toc, /<details[^>]*lg:hidden/);
  assert.match(toc, /<summary[^>]*>\s*On this page\s*<\/summary>/);
  assert.match(toc, /aria-label="On this page"/);
  assert.match(toc, /aria-current=\{[^}]*=== activeId \? "location" : undefined\}/);

  const prevNext = readSource("../src/components/content/PrevNext.tsx");
  assert.match(prevNext, /buildRegistry\(\)/);
  assert.match(prevNext, /registry\.theory/);
  assert.match(prevNext, /topicArea/);
  assert.match(prevNext, /aria-label="Article navigation within this section"/);
});

test("heading anchors are hand-written, with no new packages", () => {
  const anchors = readSource("../src/content/heading-anchors.ts");
  assert.match(anchors, /export function slugifyHeading/);
  assert.doesNotMatch(anchors, /^\s*import\s.+from\s/m);

  const pkg = JSON.parse(readSource("../package.json"));
  const deps = { ...pkg.dependencies, ...pkg.devDependencies };
  for (const name of ["rehype-slug", "rehype-autolink-headings", "github-slugger"]) {
    assert.equal(name in deps, false, `${name} must not be added for SITE-03`);
  }
});

// --- exported HTML checks -------------------------------------------------

function stripDynamicMarkup(html) {
  return html.replace(/<script[\s\S]*?<\/script>/g, "").replace(/<style[\s\S]*?<\/style>/g, "");
}

/**
 * Reads the reading-layout contract out of one exported article page: heading
 * ids, the anchor link each heading should carry and the contents rail links.
 */
function scanArticlePage(html) {
  const dom = stripDynamicMarkup(html);
  const headings = [];

  for (const heading of dom.matchAll(/<h([1-6])([^>]*)>([\s\S]*?)<\/h\1>/g)) {
    const id = (heading[2].match(/\sid="([^"]+)"/) || [])[1];
    if (!id) continue;
    const hrefs = [];
    for (const link of heading[3].matchAll(/href="#([^"]+)"/g)) {
      hrefs.push(link[1]);
    }
    headings.push({ level: Number(heading[1]), id, hrefs });
  }

  const ids = new Set(headings.map((heading) => heading.id));
  const dangling = [];
  const missingAnchor = [];
  for (const heading of headings) {
    if (heading.hrefs.indexOf(heading.id) === -1) {
      missingAnchor.push(heading.id);
    }
    for (const href of heading.hrefs) {
      if (!ids.has(href)) {
        dangling.push(`${heading.id} -> #${href}`);
      }
    }
  }

  const tocMatch = dom.match(/<nav aria-label="On this page">([\s\S]*?)<\/nav>/);
  const tocHrefs = [];
  if (tocMatch) {
    for (const link of tocMatch[1].matchAll(/href="#([^"]+)"/g)) {
      tocHrefs.push(link[1]);
    }
  }

  return {
    headings,
    dangling,
    missingAnchor,
    tocHrefs,
    hasMeasure: dom.indexOf("max-w-[70ch]") !== -1,
    h1Count: (dom.match(/<h1[\s>]/g) || []).length,
  };
}

function assertReadingContract(relativeFile, html, violations) {
  const seen = scanArticlePage(html);
  const tocLevelHeadings = seen.headings.filter(
    (heading) => heading.level >= 2 && heading.level <= 4
  );
  const byLevel = seen.headings.filter(
    (heading) => heading.level === 3 || heading.level === 4
  );
  const ids = seen.headings.map((heading) => heading.id);

  if (seen.h1Count > 1) {
    violations.push(`${relativeFile}: ${seen.h1Count} h1 headings, expected one`);
  }
  const duplicated = ids.filter((id, index) => ids.indexOf(id) !== index);
  if (duplicated.length > 0) {
    violations.push(
      `${relativeFile}: duplicate heading ids ${[...new Set(duplicated)].join(", ")}`
    );
  }
  if (seen.missingAnchor.length > 0) {
    violations.push(
      `${relativeFile}: heading without its own anchor link ${[...new Set(seen.missingAnchor)].join(", ")}`
    );
  }
  if (seen.dangling.length > 0) {
    violations.push(
      `${relativeFile}: heading anchors point nowhere ${seen.dangling.join(", ")}`
    );
  }
  for (const href of seen.tocHrefs) {
    if (ids.indexOf(href) === -1) {
      violations.push(`${relativeFile}: contents link #${href} has no heading id`);
    } else if (!tocLevelHeadings.some((heading) => heading.id === href)) {
      violations.push(`${relativeFile}: contents link #${href} is not an h2/h3/h4 heading`);
    }
  }
  if (byLevel.length >= 3 && seen.tocHrefs.length === 0) {
    violations.push(`${relativeFile}: ${byLevel.length} h3/h4 headings but no contents rail`);
  }
  if (tocLevelHeadings.length < 3 && seen.tocHrefs.length > 0) {
    violations.push(`${relativeFile}: contents rail shown for only ${tocLevelHeadings.length} h2/h3/h4 headings`);
  }
  if (seen.headings.length > 0 && !seen.hasMeasure) {
    violations.push(`${relativeFile}: no prose max-w-[70ch] measure class`);
  }
}

const ARTICLE_ROOTS = [
  "theory",
  "patterns",
  "lld",
  "hld-concepts",
  "hld",
  "genai",
  "coding",
  "case-studies",
];
const PAGES_PER_ROOT = 6;

function walkIndexHtml(dir) {
  return fs.readdirSync(dir, { withFileTypes: true }).flatMap((entry) => {
    const fullPath = path.join(dir, entry.name);
    if (entry.isDirectory()) return walkIndexHtml(fullPath);
    return entry.isFile() && entry.name === "index.html" ? [fullPath] : [];
  });
}

/** Deterministic sample: every root contributes at most PAGES_PER_ROOT pages. */
function sampleArticlePages(outDir) {
  const files = [];
  for (const root of ARTICLE_ROOTS) {
    const rootDir = path.join(outDir, root);
    if (!fs.existsSync(rootDir)) continue;
    const found = walkIndexHtml(rootDir).sort();
    const step = Math.max(1, Math.ceil(found.length / PAGES_PER_ROOT));
    for (let i = 0; i < found.length && i < step * PAGES_PER_ROOT; i += step) {
      files.push(found[i]);
    }
  }
  return files;
}

test("the exported pages keep unique ids and resolvable contents links", (t) => {
  const outDir = fileURLToPath(new URL("../out", import.meta.url));
  if (!fs.existsSync(outDir)) {
    t.diagnostic(
      "apps/portal/out not built yet — run GITHUB_PAGES=true npm --prefix apps/portal run build " +
        "and re-run npm --prefix apps/portal run test to exercise the exported HTML."
    );
    return;
  }

  const pages = sampleArticlePages(outDir);
  assert.ok(pages.length > 0, `no article pages found under ${outDir}`);

  const violations = [];
  for (const file of pages) {
    const relative = path.relative(outDir, file).split(path.sep).join("/");
    assertReadingContract(relative, fs.readFileSync(file, "utf-8"), violations);
  }
  assert.deepEqual(violations, []);
});

test("every exported page has exactly one h1", (t) => {
  const outDir = fileURLToPath(new URL("../out", import.meta.url));
  if (!fs.existsSync(outDir)) {
    t.diagnostic("apps/portal/out not built yet, so the one-h1 sweep did not run.");
    return;
  }
  const offenders = [];
  let pages = 0;
  for (const file of walkIndexHtml(outDir)) {
    pages += 1;
    const dom = stripDynamicMarkup(fs.readFileSync(file, "utf-8"));
    const count = (dom.match(/<h1[\s>]/g) || []).length;
    if (count !== 1) {
      offenders.push(`${path.relative(outDir, file).split(path.sep).join("/")}: ${count}`);
    }
  }
  assert.ok(pages > 500, `only ${pages} pages exported`);
  assert.deepEqual(offenders, []);
});

test("the export scanner catches duplicated ids and dangling contents links", () => {
  const good = [
    '<article class="prose prose-slate max-w-[70ch]">',
    '<h3 id="one">One<a class="heading-anchor" href="#one">#</a></h3>',
    '<h3 id="two">Two<a class="heading-anchor" href="#two">#</a></h3>',
    '<h4 id="three">Three<a class="heading-anchor" href="#three">#</a></h4>',
    '<nav aria-label="On this page"><ul><li><a href="#one">One</a></li>',
    '<li><a href="#two">Two</a></li><li><a href="#three">Three</a></li></ul></nav>',
    "<script>self.__next_f.push([1,\"<h3 id=\\\"one\\\">dup</h3>\"])</script>",
  ].join("");
  const clean = [];
  assertReadingContract("good/index.html", good, clean);
  assert.deepEqual(clean, []);

  const broken = [
    '<div class="prose max-w-[70ch]">',
    '<h3 id="one">One<a class="heading-anchor" href="#missing">#</a></h3>',
    '<h3 id="one">One again</h3>',
    '<nav aria-label="On this page"><a href="#one">One</a><a href="#gone">Gone</a></nav>',
  ].join("");
  const found = [];
  assertReadingContract("broken/index.html", broken, found);
  assert.deepEqual(
    found.map((line) => line.split(": ").slice(1).join(": ")),
    [
      "duplicate heading ids one",
      "heading without its own anchor link one",
      "heading anchors point nowhere one -> #missing",
      "contents link #gone has no heading id",
      "contents rail shown for only 2 h2/h3/h4 headings",
    ]
  );

  const measured = [];
  assertReadingContract(
    "no-measure/index.html",
    '<h3 id="a">A<a class="heading-anchor" href="#a">#</a></h3>',
    measured
  );
  assert.deepEqual(measured, ["no-measure/index.html: no prose max-w-[70ch] measure class"]);

  const stacked = [];
  assertReadingContract(
    "stacked/index.html",
    '<h1>Page</h1><div class="prose max-w-[70ch]"><h1>Tab one</h1><h1 class="x">Tab two</h1></div>',
    stacked
  );
  assert.deepEqual(stacked, ["stacked/index.html: 3 h1 headings, expected one"]);

  // A page without headings must stay silent.
  const empty = [];
  assertReadingContract("empty/index.html", '<div class="prose">text</div>', empty);
  assert.deepEqual(empty, []);
});
import "./require-export.mjs";
