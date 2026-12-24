import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test, { after } from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

const portalRoot = fileURLToPath(new URL("..", import.meta.url));
const testsDir = path.dirname(fileURLToPath(import.meta.url));
const tempDir = fs.mkdtempSync(path.join(testsDir, ".tmp-mermaid-"));

after(() => {
  fs.rmSync(tempDir, { recursive: true, force: true });
});

function readSource(relativePath) {
  return fs.readFileSync(path.join(portalRoot, relativePath), "utf-8");
}

function readFixture(name) {
  return fs.readFileSync(path.join(testsDir, "fixtures", name), "utf-8");
}

function walkFiles(dir, predicate) {
  if (!fs.existsSync(dir)) return [];
  return fs.readdirSync(dir, { withFileTypes: true }).flatMap((entry) => {
    const fullPath = path.join(dir, entry.name);
    if (entry.isDirectory()) return walkFiles(fullPath, predicate);
    return entry.isFile() && predicate(entry.name) ? [fullPath] : [];
  });
}

async function importLoaderModule() {
  const modulePaths = [
    "src/content/safe-content.ts",
    "src/content/loader.ts",
  ];

  for (const candidate of modulePaths) {
    const modulePath = path.join(portalRoot, candidate);
    const source = fs
      .readFileSync(modulePath, "utf-8")
      .replace('from "./safe-content";', 'from "./safe-content.mjs";');
    const transpiled = ts.transpileModule(source, {
      compilerOptions: {
        esModuleInterop: true,
        module: ts.ModuleKind.ES2022,
        target: ts.ScriptTarget.ES2022,
      },
    });
    const outputPath = path.join(
      tempDir,
      path.basename(candidate).replace(/\.ts$/, ".mjs")
    );
    fs.writeFileSync(outputPath, transpiled.outputText);
  }

  return import(pathToFileURL(path.join(tempDir, "loader.mjs")).href);
}

async function importMermaidUtils() {
  const modulePath = path.join(
    portalRoot,
    "src/components/content/mermaid-utils.ts"
  );
  const transpiled = ts.transpileModule(fs.readFileSync(modulePath, "utf-8"), {
    compilerOptions: {
      esModuleInterop: true,
      module: ts.ModuleKind.ES2022,
      target: ts.ScriptTarget.ES2022,
    },
  });
  const outputPath = path.join(tempDir, "mermaid-utils.mjs");
  fs.writeFileSync(outputPath, transpiled.outputText);
  return import(pathToFileURL(outputPath).href);
}

const { renderMarkdown } = await importLoaderModule();
const {
  MERMAID_FALLBACK_NOTICE,
  excludeFromJson,
  findMermaidBlocks,
  hasMermaidBlocks,
  pickMermaidTheme,
  renderMermaidSource,
} = await importMermaidUtils();

async function importMermaidBlock() {
  const modulePath = path.join(
    portalRoot,
    "src/components/content/MermaidBlock.tsx"
  );
  const source = fs
    .readFileSync(modulePath, "utf-8")
    .replace('"@/components/content/mermaid-utils"', '"./mermaid-utils.mjs"');
  const transpiled = ts.transpileModule(source, {
    compilerOptions: {
      esModuleInterop: true,
      jsx: ts.JsxEmit.ReactJSX,
      module: ts.ModuleKind.ES2022,
      target: ts.ScriptTarget.ES2022,
    },
  });
  const outputPath = path.join(tempDir, "MermaidBlock.mjs");
  fs.writeFileSync(outputPath, transpiled.outputText);
  return import(pathToFileURL(outputPath).href);
}

const { prepareMermaidSource } = await importMermaidBlock();

test("helper detects flowchart and sequence diagram blocks while preserving .mmd links", async () => {
  const flowchartMd = readFixture("mermaid-flowchart.md");
  const sequenceMd = readFixture("mermaid-sequence.md");

  const { html: flowchartHtml } = await renderMarkdown(flowchartMd);
  const { html: sequenceHtml } = await renderMarkdown(sequenceMd);

  assert.equal(hasMermaidBlocks(flowchartHtml), true);
  assert.equal(hasMermaidBlocks(sequenceHtml), true);

  const flowchartBlocks = findMermaidBlocks(flowchartHtml);
  assert.equal(flowchartBlocks.length, 1);
  assert.match(flowchartBlocks[0].source, /^flowchart LR/);
  assert.match(flowchartBlocks[0].source, /Client --> Gateway/);
  assert.match(flowchartBlocks[0].source, /Gateway --> Service/);
  assert.match(
    flowchartHtml,
    /<a href="\.\.\/\.\.\/\.\.\/\.\.\/diagrams\/patterns\/behavioral\/observer\.mmd">architecture diagram<\/a>/,
    "links to .mmd files stay unchanged"
  );

  const sequenceBlocks = findMermaidBlocks(sequenceHtml);
  assert.equal(sequenceBlocks.length, 1);
  assert.match(sequenceBlocks[0].source, /^sequenceDiagram/);
  assert.match(sequenceBlocks[0].source, /Alice->>Bob: Request/);
  assert.match(sequenceBlocks[0].source, /Bob-->>Alice: Response/);
});

test("helper ignores non-mermaid code blocks and reports false when no diagram exists", async () => {
  const combinedMd = [
    readFixture("mermaid-flowchart.md"),
    "```python\nprint('hello')\n```",
    readFixture("mermaid-sequence.md"),
  ].join("\n\n");

  const { html: combinedHtml } = await renderMarkdown(combinedMd);
  const blocks = findMermaidBlocks(combinedHtml);
  assert.equal(blocks.length, 2);
  assert.match(blocks[0].source, /^flowchart LR/);
  assert.match(blocks[1].source, /^sequenceDiagram/);

  const { html: plainHtml } = await renderMarkdown(
    "# Plain Article\n\n```java\nint x = 1;\n```"
  );
  assert.equal(hasMermaidBlocks(plainHtml), false);
  assert.deepEqual(findMermaidBlocks(plainHtml), []);
});

test("a React-owned element no longer breaks JSON.stringify inside Mermaid", () => {
  const html = {};
  html.__reactFiber = { stateNode: html };
  const selection = { _parents: [html] };
  assert.throws(() => JSON.stringify(selection), /circular/);

  excludeFromJson(html);
  excludeFromJson(html);
  assert.equal(JSON.stringify(selection), '{"_parents":[null]}');
  assert.deepEqual(Object.keys(html), ["__reactFiber"]);

  assert.match(
    readSource("src/components/content/MermaidBlock.tsx"),
    /excludeFromJson\(document\.documentElement\);/
  );
});

test("pickMermaidTheme maps the html dark class to dark or default", () => {
  assert.equal(pickMermaidTheme(""), "default");
  assert.equal(pickMermaidTheme("antialiased"), "default");
  assert.equal(pickMermaidTheme("dark"), "dark");
  assert.equal(pickMermaidTheme("antialiased dark"), "dark");
  assert.equal(pickMermaidTheme("solarized-dark"), "default");
  assert.equal(pickMermaidTheme(null), "default");
  assert.equal(pickMermaidTheme(undefined), "default");
  assert.equal(
    pickMermaidTheme({ contains: (token) => token === "dark" }),
    "dark"
  );
  assert.equal(
    pickMermaidTheme({ contains: () => false }),
    "default"
  );
});

test("prepareMermaidSource adds dark text color to fill-only style/classDef lines only in dark mode", () => {
  const source = [
    "graph LR",
    "    P1 --> R1",
    "    style P1 fill:#e3f2fd,stroke:#1565c0",
    "    classDef store fill:#f9f,stroke:#333,stroke-width:2px;",
    "    classDef bad fill:#5a2727,stroke:#e74c3c,stroke-width:1px,color:#fff;",
    "    style Note stroke:#333",
  ].join("\n");

  assert.equal(prepareMermaidSource(source, "default"), source);

  assert.equal(
    prepareMermaidSource(source, "dark"),
    [
      "graph LR",
      "    P1 --> R1",
      "    style P1 fill:#e3f2fd,stroke:#1565c0,color:#111827",
      "    classDef store fill:#f9f,stroke:#333,stroke-width:2px,color:#111827;",
      "    classDef bad fill:#5a2727,stroke:#e74c3c,stroke-width:1px,color:#fff;",
      "    style Note stroke:#333",
    ].join("\n")
  );
});

test("deliberately broken diagram falls back to source with notice", async () => {
  const brokenMd = readFixture("mermaid-broken.md");
  const { html } = await renderMarkdown(brokenMd);
  const blocks = findMermaidBlocks(html);

  assert.equal(blocks.length, 1);
  const brokenSource = blocks[0].source;
  assert.match(brokenSource, /not-a-valid-diagram/);

  const failingRenderer = {
    async render() {
      throw new Error("Syntax error in text");
    },
  };

  const failure = await renderMermaidSource(
    failingRenderer,
    "mermaid-test-broken",
    brokenSource
  );
  assert.equal(failure.ok, false);
  assert.equal(failure.source, brokenSource);
  assert.equal(
    failure.notice,
    "Diagram could not be rendered; showing source."
  );
  assert.equal(failure.notice, MERMAID_FALLBACK_NOTICE);

  const nonSvgRenderer = {
    async render() {
      return { svg: "<div>invalid</div>" };
    },
  };
  const invalidOutput = await renderMermaidSource(
    nonSvgRenderer,
    "mermaid-test-invalid",
    brokenSource
  );
  assert.equal(invalidOutput.ok, false);
  assert.equal(invalidOutput.source, brokenSource);
  assert.equal(invalidOutput.notice, MERMAID_FALLBACK_NOTICE);

  const emptyResult = await renderMermaidSource(
    failingRenderer,
    "mermaid-test-empty",
    "   "
  );
  assert.equal(emptyResult.ok, false);
  assert.equal(emptyResult.source, "   ");
  assert.equal(emptyResult.notice, MERMAID_FALLBACK_NOTICE);

  const workingRenderer = {
    async render(id, text) {
      return { svg: `<svg id="${id}">${text}</svg>` };
    },
  };
  const success = await renderMermaidSource(
    workingRenderer,
    "mermaid-test-ok",
    "flowchart LR\n  A --> B"
  );
  assert.equal(success.ok, true);
  assert.match(success.svg, /<svg id="mermaid-test-ok">/);
  assert.equal(success.source, "flowchart LR\n  A --> B");
});

test("mermaid is only reached via dynamic import inside MermaidBlock", () => {
  const srcFiles = walkFiles(path.join(portalRoot, "src"), (name) =>
    /\.(ts|tsx|js|jsx|mjs)$/.test(name)
  );
  assert.ok(srcFiles.length > 0, "expected portal source files");

  for (const file of srcFiles) {
    const rel = path.relative(portalRoot, file).split(path.sep).join("/");
    const source = fs.readFileSync(file, "utf-8");

    assert.doesNotMatch(
      source,
      /^\s*import\b[\s\S]*?\bfrom\s*["']mermaid["']/m,
      `${rel} must not statically import mermaid`
    );
    assert.doesNotMatch(
      source,
      /\bimport\s*["']mermaid["']/,
      `${rel} must not side-effect import mermaid`
    );
    assert.doesNotMatch(
      source,
      /\brequire\(\s*["']mermaid["']\s*\)/,
      `${rel} must not require mermaid`
    );
  }

  const blockSource = readSource("src/components/content/MermaidBlock.tsx");
  assert.match(blockSource, /^"use client";/);
  assert.match(blockSource, /await import\("mermaid"\)/);
  assert.match(blockSource, /if \(codeElements\.length === 0\) return;/);
  assert.match(blockSource, /securityLevel:\s*"strict"/);
  assert.match(blockSource, /startOnLoad:\s*false/);
  assert.match(blockSource, /new MutationObserver\(/);
  assert.match(blockSource, /attributeFilter:\s*\["class"\]/);
  assert.match(blockSource, /observer\.disconnect\(\)/);
  assert.match(blockSource, /MERMAID_SOURCE_ATTR/);
  assert.match(blockSource, /MERMAID_FALLBACK_NOTICE/);
  assert.doesNotMatch(blockSource, /dangerouslySetInnerHTML/);

  const rendererSource = readSource("src/components/content/MarkdownRenderer.tsx");
  assert.match(rendererSource, /<MermaidBlock>/);
  assert.match(rendererSource, /max-w-\[70ch\]/);
});

test("exported pages without mermaid blocks reference no mermaid chunk while MermaidBlock is in the build", (t) => {
  const outDir = path.join(portalRoot, "out");
  if (!fs.existsSync(outDir)) {
    return t.skip("apps/portal/out is not built yet");
  }

  const chunksDir = path.join(outDir, "_next", "static", "chunks");
  assert.ok(fs.existsSync(chunksDir), "missing out/_next/static/chunks");

  const chunkFiles = walkFiles(chunksDir, (name) => name.endsWith(".js"));
  assert.ok(chunkFiles.length > 0, "no JS chunks found in out/_next/static/chunks");

  const chunkContents = new Map(
    chunkFiles.map((file) => [
      path.relative(outDir, file).split(path.sep).join("/"),
      fs.readFileSync(file, "utf-8"),
    ])
  );

  const componentChunks = new Set(
    [...chunkContents.entries()]
      .filter(
        ([, code]) =>
          code.includes(MERMAID_FALLBACK_NOTICE) &&
          code.includes("data-mermaid-diagram")
      )
      .map(([rel]) => rel)
  );
  assert.ok(
    componentChunks.size > 0,
    "MermaidBlock component code was not found in built JS chunks"
  );

  const mermaidLibraryChunks = new Set(
    [...chunkContents.entries()]
      .filter(([, code]) =>
        code.includes("Diagrams beginning with --- are not valid.")
      )
      .map(([rel]) => rel)
  );

  const articleRoots = new Set([
    "theory",
    "patterns",
    "coding",
    "lld",
    "hld-concepts",
    "hld",
    "genai",
    "case-studies",
  ]);
  const nonMermaidArticlePage = walkFiles(
    outDir,
    (name) => name === "index.html"
  )
    .sort()
    .find((file) => {
      const rel = path.relative(outDir, file).split(path.sep).join("/");
      const segments = rel.split("/");
      if (segments.length < 3 || !articleRoots.has(segments[0])) return false;
      const html = fs.readFileSync(file, "utf-8");
      return !html.includes("language-mermaid");
    });

  assert.ok(
    nonMermaidArticlePage,
    "expected at least one exported article page without a mermaid block"
  );

  const pagesToCheck = [path.join(outDir, "index.html"), nonMermaidArticlePage];

  for (const pagePath of pagesToCheck) {
    const html = fs.readFileSync(pagePath, "utf-8");
    const relPage = path.relative(outDir, pagePath).split(path.sep).join("/");
    assert.doesNotMatch(html, /language-mermaid/, relPage);

    const referencedChunkPaths = [
      ...html.matchAll(
        /<(?:script|link)\b[^>]*\b(?:src|href)=["']([^"']+\.js(?:\?[^"']*)?)["']/gi
      ),
    ]
      .map((match) => match[1])
      .map((url) => {
        assert.doesNotMatch(
          url,
          /mermaid/i,
          `${relPage} referenced mermaid script URL ${url}`
        );
        return url.match(/(_next\/static\/chunks\/[^?#]+\.js)/)?.[1] ?? null;
      })
      .filter(Boolean);

    for (const chunkRel of referencedChunkPaths) {
      assert.equal(
        mermaidLibraryChunks.has(chunkRel),
        false,
        `${relPage} loaded mermaid library chunk ${chunkRel}`
      );
    }

    if (pagePath === nonMermaidArticlePage) {
      assert.ok(
        referencedChunkPaths.some((chunkRel) => componentChunks.has(chunkRel)),
        `${relPage} should load the MermaidBlock component chunk without loading mermaid`
      );
    }
  }
});
import "./require-export.mjs";
