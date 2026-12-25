import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test, { after } from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

const portalRoot = fileURLToPath(new URL("..", import.meta.url));
const testsDir = path.dirname(fileURLToPath(import.meta.url));
const tempDir = fs.mkdtempSync(path.join(testsDir, ".tmp-search-"));

after(() => {
  fs.rmSync(tempDir, { recursive: true, force: true });
});

function readSource(relativePath) {
  return fs.readFileSync(path.join(portalRoot, relativePath), "utf-8");
}

function walkFiles(dir, predicate) {
  if (!fs.existsSync(dir)) return [];
  return fs.readdirSync(dir, { withFileTypes: true }).flatMap((entry) => {
    const fullPath = path.join(dir, entry.name);
    if (entry.isDirectory()) return walkFiles(fullPath, predicate);
    return entry.isFile() && predicate(entry.name) ? [fullPath] : [];
  });
}

async function importSearchKeys() {
  const modulePath = path.join(
    portalRoot,
    "src/components/layout/search-keys.ts"
  );
  const transpiled = ts.transpileModule(fs.readFileSync(modulePath, "utf-8"), {
    compilerOptions: {
      esModuleInterop: true,
      module: ts.ModuleKind.ES2022,
      target: ts.ScriptTarget.ES2022,
    },
  });
  const outputPath = path.join(tempDir, "search-keys.mjs");
  fs.writeFileSync(outputPath, transpiled.outputText);
  return import(pathToFileURL(outputPath).href);
}

const { getSearchKeyAction, moveActiveResultIndex } = await importSearchKeys();
const siteConfig = await import(
  pathToFileURL(path.join(portalRoot, "site-config.mjs")).href
);
const exportChecker = await import(
  pathToFileURL(path.join(portalRoot, "scripts", "check-static-export.mjs"))
    .href
);

test("search key helper maps Ctrl+K, Cmd+K, Escape, arrows, and Enter", () => {
  assert.equal(
    getSearchKeyAction({ key: "k", ctrlKey: true, metaKey: false }),
    "toggle"
  );
  assert.equal(
    getSearchKeyAction({ key: "k", ctrlKey: false, metaKey: true }),
    "toggle"
  );
  assert.equal(
    getSearchKeyAction({ key: "K", ctrlKey: false, metaKey: true }),
    "toggle"
  );
  assert.equal(
    getSearchKeyAction({ key: "k", ctrlKey: false, metaKey: false }),
    "none"
  );
  assert.equal(
    getSearchKeyAction({
      key: "k",
      ctrlKey: true,
      metaKey: false,
      altKey: true,
    }),
    "none"
  );

  assert.equal(
    getSearchKeyAction({ key: "Escape", ctrlKey: false, metaKey: false }),
    "close"
  );
  assert.equal(
    getSearchKeyAction({ key: "ArrowDown", ctrlKey: false, metaKey: false }),
    "next"
  );
  assert.equal(
    getSearchKeyAction({ key: "ArrowUp", ctrlKey: false, metaKey: false }),
    "prev"
  );
  assert.equal(
    getSearchKeyAction({ key: "Enter", ctrlKey: false, metaKey: false }),
    "select"
  );
  assert.equal(
    getSearchKeyAction({ key: "Enter", ctrlKey: true, metaKey: false }),
    "none"
  );
  assert.equal(
    getSearchKeyAction({ key: "a", ctrlKey: false, metaKey: false }),
    "none"
  );
});

test("moveActiveResultIndex navigates results with wrap-around", () => {
  assert.equal(moveActiveResultIndex(-1, 1, 0), -1);
  assert.equal(moveActiveResultIndex(0, -1, 0), -1);
  assert.equal(moveActiveResultIndex(-1, 1, 3), 0);
  assert.equal(moveActiveResultIndex(-1, -1, 3), 2);
  assert.equal(moveActiveResultIndex(0, 1, 3), 1);
  assert.equal(moveActiveResultIndex(2, 1, 3), 0);
  assert.equal(moveActiveResultIndex(0, -1, 3), 2);
  assert.equal(moveActiveResultIndex(2, -1, 3), 1);
});

test("SearchBox loads Pagefind dynamically with webpackIgnore and renders a dialog", () => {
  const source = readSource("src/components/layout/SearchBox.tsx");

  assert.match(source, /`\$\{basePath\}\/pagefind\/pagefind\.js`/);
  assert.match(source, /import\(\s*\/\*\s*webpackIgnore:\s*true\s*\*\/\s*url\s*\)/);
  assert.match(source, /from ["']@\/components\/layout\/search-keys["']/);
  assert.match(source, /role="dialog"/);
  assert.match(source, /aria-modal="true"/);
  assert.doesNotMatch(source, /dangerouslySetInnerHTML/);
});

test("article wrapper conditionally carries data-pagefind-body and layout stops embedding search entries", () => {
  const renderer = readSource("src/components/content/MarkdownRenderer.tsx");
  assert.match(renderer, /searchable = true/);
  assert.match(
    renderer,
    /searchable \? \{ "data-pagefind-body": "" \} : \{\}/
  );

  for (const route of [
    "src/app/reveal/quiz-answer/[quiz]/page.tsx",
    "src/app/reveal/solution/[type]/[slug]/page.tsx",
  ]) {
    const revealPage = readSource(route);
    assert.match(revealPage, /<MarkdownRenderer html=\{[^}]*\} searchable=\{false\} \/>/);
    assert.match(revealPage, /<article data-pagefind-ignore="" data-reveal-content="">/);
  }

  const revealPanel = readSource("src/components/content/RevealPanel.tsx");
  assert.match(revealPanel, /querySelector\("\[data-reveal-content\]"\)/);

  const articlePage = readSource("src/components/content/ContentArticlePage.tsx");
  assert.match(articlePage, /getDraftHrefs\(\)\.has\(item\.href\)/);
  assert.match(articlePage, /item\.status !== "coming-soon"/);

  const layout = readSource("src/app/layout.tsx");
  assert.match(layout, /data-base-path=\{basePath\}/);
  assert.match(layout, /searchEntries=\{\[\]\}/);
  assert.doesNotMatch(layout, /searchEntries=\{searchEntries\}/);
});

test("quiz, interview, flashcard, and hub pages expose searchable page content", () => {
  for (const route of [
    "src/app/quizzes/page.tsx",
    "src/app/quizzes/[quiz]/page.tsx",
    "src/app/interview/page.tsx",
    "src/app/interview/[type]/[project]/page.tsx",
    "src/app/flashcards/page.tsx",
    "src/app/flashcards/[deck]/page.tsx",
    "src/app/theory/page.tsx",
    "src/app/theory/[topicArea]/page.tsx",
    "src/app/patterns/page.tsx",
    "src/app/patterns/[category]/page.tsx",
    "src/app/lld/page.tsx",
    "src/app/hld/page.tsx",
    "src/app/hld-concepts/page.tsx",
    "src/app/genai/page.tsx",
    "src/app/genai/concepts/page.tsx",
    "src/app/genai/lld/page.tsx",
    "src/app/genai/hld/page.tsx",
    "src/app/resources/page.tsx",
    "src/app/resources/[category]/page.tsx",
    "src/app/case-studies/page.tsx",
    "src/app/coding/page.tsx",
  ]) {
    assert.match(readSource(route), /data-pagefind-body/, route);
  }

  assert.match(
    readSource("src/components/content/RevealPanel.tsx"),
    /data-pagefind-ignore/
  );
  assert.match(
    readSource("src/components/content/SiblingNav.tsx"),
    /data-pagefind-ignore/
  );
  assert.match(
    readSource("src/app/flashcards/[deck]/FlashcardViewer.tsx"),
    /data-pagefind-ignore/
  );
});

test("package.json postbuild runs pagefind over out/", () => {
  const pkg = JSON.parse(readSource("package.json"));
  assert.equal(pkg.scripts.build, "GITHUB_PAGES=true next build");
  assert.match(pkg.scripts.postbuild ?? "", /\bpagefind\b.*--site\s+out\b/);
});

test("check-static-export accepts out/pagefind/ and excludes pagefind assets from route JS budget", () => {
  const mockOut = fs.mkdtempSync(path.join(tempDir, "mock-out-"));
  fs.mkdirSync(path.join(mockOut, "_next", "static", "chunks"), {
    recursive: true,
  });
  fs.mkdirSync(path.join(mockOut, "pagefind"), { recursive: true });

  fs.writeFileSync(
    path.join(mockOut, "_next", "static", "chunks", "app.js"),
    "console.log('app');"
  );
  fs.writeFileSync(
    path.join(mockOut, "pagefind", "pagefind.js"),
    "x".repeat(600000)
  );
  fs.writeFileSync(
    path.join(mockOut, "pagefind", "index.html"),
    '<html><body><a href="/nonexistent-playground-link">bad</a></body></html>'
  );
  const activeBasePath = siteConfig.normalizeBasePath(
    process.env.BASE_PATH ??
      process.env.GITHUB_PAGES_BASE_PATH ??
      siteConfig.DEFAULT_GITHUB_PAGES_BASE_PATH
  );
  fs.writeFileSync(
    path.join(mockOut, "index.html"),
    `<html><head><script src="${activeBasePath}/_next/static/chunks/app.js"></script><script src="${activeBasePath}/pagefind/pagefind.js"></script></head><body>home</body></html>`
  );

  exportChecker.validateInternalLinks(mockOut);
  const measured = exportChecker.measureRouteJs(mockOut);
  assert.equal(measured.has("pagefind/index.html"), false);
  assert.equal(
    measured.get("index.html"),
    Buffer.byteLength("console.log('app');")
  );
});

test("exported site includes Pagefind index and omits embedded search entries", (t) => {
  const outDir = path.join(portalRoot, "out");
  if (!fs.existsSync(outDir)) {
    return t.skip("apps/portal/out is not built yet");
  }

  assert.ok(
    fs.existsSync(path.join(outDir, "pagefind", "pagefind.js")),
    "expected out/pagefind/pagefind.js"
  );

  const indexHtml = fs.readFileSync(path.join(outDir, "index.html"), "utf-8");
  assert.doesNotMatch(
    indexHtml,
    /"searchText":/,
    "out/index.html should not embed the serialized SearchEntry list"
  );

  const articleHtmlPath = walkFiles(
    path.join(outDir, "lld"),
    (name) => name === "index.html"
  )
    .sort()
    .find((file) => {
      const rel = path.relative(outDir, file).split(path.sep).join("/");
      return rel.split("/").length === 3;
    });

  assert.ok(articleHtmlPath, "expected an exported article page under out/lld/");
  const articleHtml = fs.readFileSync(articleHtmlPath, "utf-8");
  assert.match(articleHtml, /\bdata-pagefind-body\b/);
  assert.doesNotMatch(
    articleHtml,
    /"searchText":/,
    "exported article page should not embed the serialized SearchEntry list"
  );
});
import "./require-export.mjs";
