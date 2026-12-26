import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { createRequire } from "node:module";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const dir = fs.mkdtempSync(path.join(portalRoot, ".tmp-diagrams-"));
const repo = fs.mkdtempSync(path.join(os.tmpdir(), "portal-diagrepo-"));
test.after(() => {
  fs.rmSync(dir, { recursive: true, force: true });
  fs.rmSync(repo, { recursive: true, force: true });
});
const require = createRequire(path.join(portalRoot, "package.json"));
const React = require("react");
const { renderToStaticMarkup } = require("react-dom/server");
const read = (rel) => fs.readFileSync(path.join(portalRoot, rel), "utf-8");
const compile = (src) =>
  ts.transpileModule(src, {
    compilerOptions: { module: ts.ModuleKind.ES2022, target: ts.ScriptTarget.ES2022, jsx: ts.JsxEmit.ReactJSX },
  }).outputText;
const w = (name, text) => fs.writeFileSync(path.join(dir, name), text);

w("slug-title.mjs", compile(read("src/lib/slug-title.ts")));
w("diagram-paths.mjs", compile(read("src/content/diagram-paths.ts")).replace('"@/lib/slug-title"', '"./slug-title.mjs"'));
w("safe-content.mjs", `export const REPO_ROOT = ${JSON.stringify(repo)};\n`);
w("loader.mjs", `import fs from "fs"; import path from "path";
export function loadFile(rel) { const p = path.join(${JSON.stringify(repo)}, rel); return fs.existsSync(p) ? fs.readFileSync(p, "utf-8") : null; }\n`);
w("source-provenance.mjs", `export const blocked = new Set(); export function isBlockedBySourceProvenance(p) { return blocked.has(p); }\n`);
w(
  "diagrams.mjs",
  compile(read("src/content/diagrams.ts"))
    .replace('"./loader"', '"./loader.mjs"')
    .replace('"./safe-content"', '"./safe-content.mjs"')
    .replace('"./source-provenance"', '"./source-provenance.mjs"')
    .replace('"./diagram-paths"', '"./diagram-paths.mjs"')
);
w("mermaid-block.mjs", `import React from "react"; export function MermaidBlock({ children }) { return React.createElement("div", { "data-mermaid-block": "1" }, children); }\n`);
w(
  "diagram-list.mjs",
  compile(read("src/components/content/DiagramList.tsx")).replace('"@/components/content/MermaidBlock"', '"./mermaid-block.mjs"').replace(/^import type.*$/m, "")
);
const dp = await import(pathToFileURL(path.join(dir, "diagram-paths.mjs")).href);
const dg = await import(pathToFileURL(path.join(dir, "diagrams.mjs")).href);
const prov = await import(pathToFileURL(path.join(dir, "source-provenance.mjs")).href);
const { DiagramList } = await import(pathToFileURL(path.join(dir, "diagram-list.mjs")).href);

test("resolveMmdPath resolves relative .mmd links and rejects everything else", () => {
  const doc = "06-genai-systems/00-concepts/agents/README.md";
  assert.equal(dp.resolveMmdPath(doc, "../../diagrams/loop.mmd"), "06-genai-systems/diagrams/loop.mmd");
  assert.equal(dp.resolveMmdPath(doc, "diagrams/a.mmd#top"), "06-genai-systems/00-concepts/agents/diagrams/a.mmd");
  assert.equal(dp.resolveMmdPath(doc, "./diagrams/a.MMD"), "06-genai-systems/00-concepts/agents/diagrams/a.MMD");
  assert.equal(dp.resolveMmdPath(doc, "/diagrams/arch.mmd"), "diagrams/arch.mmd");
  assert.equal(dp.resolveMmdPath(doc, "../../../../../x.mmd"), null, "leaves the repo");
  assert.equal(dp.resolveMmdPath(doc, "https://example.com/a.mmd"), null);
  assert.equal(dp.resolveMmdPath(doc, "//example.com/a.mmd"), null);
  assert.equal(dp.resolveMmdPath(doc, "notes.md"), null);
  assert.equal(dp.resolveMmdPath(doc, "a.mmd.md"), null);
  assert.equal(dp.resolveMmdPath(doc, ""), null);
});

test("extractMmdPaths finds markdown links to .mmd files, in order, once", () => {
  const md = [
    "See [loop](../../diagrams/loop.mmd) and [flow](<diagrams/flow.mmd#a>).",
    "Again [loop](../../diagrams/loop.mmd).",
    "[page](./PROBLEM.md) [ext](https://x.org/a.mmd) ![img](pic.png)",
    "[out](../../../../../escape.mmd)",
  ].join("\n");
  assert.deepEqual(dp.extractMmdPaths(md, "06-genai-systems/00-concepts/agents/README.md"), [
    "06-genai-systems/diagrams/loop.mmd",
    "06-genai-systems/00-concepts/agents/diagrams/flow.mmd",
  ]);
  assert.deepEqual(dp.extractMmdPaths("no links", "a/README.md"), []);
});

test("diagramId and diagramTitle are stable and readable", () => {
  assert.equal(dp.diagramId("06-genai-systems/diagrams/agent_loop.mmd"), "diagram-06-genai-systems-diagrams-agent-loop");
  assert.equal(dp.diagramId("a/B C/d.mmd"), "diagram-a-b-c-d");
  assert.notEqual(dp.diagramId("a/x-y.mmd"), dp.diagramId("a/x/y.mmd") + "z");
  assert.equal(dp.diagramTitle("x/gpu-cluster_topology.mmd"), "GPU Cluster Topology");
  assert.equal(dp.diagramTitle("x/arch.mmd"), "Arch");
  assert.equal(dp.diagramTitle("x/_flow__rag_.mmd"), "Flow RAG");
  for (const [file, title] of [
    ["rag-flow", "RAG Flow"], ["llm-eval-metrics", "LLM Eval Metrics"], ["kv-cache-paged", "KV Cache Paged"],
    ["lora-serve", "LoRA Serve"], ["oauth-pkce-exchange", "OAuth PKCE Exchange"], ["tls-tcp-vs-quic-handshake", "TLS TCP vs QUIC Handshake"],
    ["raft-election-fsm", "Raft Election FSM"], ["api-gateway", "API Gateway"], ["hyde_flow", "HyDE Flow"], ["lsm-compaction", "LSM Compaction"],
    ["pacelc-tradeoff", "PACELC Tradeoff"], ["hnsw-index", "HNSW Index"], ["mtls-handshake", "mTLS Handshake"],
  ]) assert.equal(dp.diagramTitle(`x/diagrams/${file}.mmd`), title, file);
});

const put = (rel, text) => {
  fs.mkdirSync(path.dirname(path.join(repo, rel)), { recursive: true });
  fs.writeFileSync(path.join(repo, rel), text);
};

test("loadPageDiagrams: own folder, extra dirs and files, linked diagrams; deduped, ordered, filtered", () => {
  put("04-hld-projects/p/diagrams/b.mmd", "graph B");
  put("04-hld-projects/p/diagrams/a.mmd", "graph A");
  put("04-hld-projects/p/diagrams/empty.mmd", "  \n");
  put("04-hld-projects/p/diagrams/notes.txt", "x");
  put("04-hld-projects/p/diagrams/blocked.mmd", "graph X");
  put("diagrams/04-hld-projects/p/extra.mmd", "graph E");
  put("diagrams/patterns/behavioral/s.mmd", "graph S");
  put("04-hld-projects/p/DESIGN.md", "[a](diagrams/a.mmd) [shared](../../diagrams/shared.mmd) [gone](diagrams/missing.mmd) [esc](../../../outside.mmd)");
  put("diagrams/shared.mmd", "graph SH");
  put("elsewhere/x/o.mmd", "graph O");
  put("04-hld-projects/p/PROBLEM.md", "[o](../../elsewhere/x/o.mmd)");
  prov.blocked.add("04-hld-projects/p/diagrams/blocked.mmd");
  const r = dg.loadPageDiagrams("04-hld-projects/p", ["04-hld-projects/p/DESIGN.md", null, "04-hld-projects/p/PROBLEM.md", "04-hld-projects/p/NOPE.md"], {
    dirs: ["diagrams/04-hld-projects/p"],
    files: ["diagrams/patterns/behavioral/s.mmd", "diagrams/patterns/behavioral/none.mmd"],
  });
  assert.deepEqual(r.diagrams.map((d) => d.path), [
    "04-hld-projects/p/diagrams/a.mmd",
    "04-hld-projects/p/diagrams/b.mmd",
    "diagrams/04-hld-projects/p/extra.mmd",
    "diagrams/patterns/behavioral/s.mmd",
    "diagrams/shared.mmd",
  ]);
  assert.deepEqual(r.diagrams.map((d) => d.source), ["graph A", "graph B", "graph E", "graph S", "graph SH"]);
  assert.equal(r.diagrams[0].title, "A");
  assert.equal(r.diagrams[0].id, "diagram-04-hld-projects-p-diagrams-a");
  assert.deepEqual([...r.paths].sort(), r.diagrams.map((d) => d.path).sort());
  assert.ok(!r.paths.has("elsewhere/x/o.mmd"), "roots outside the content roots are not read");
  assert.ok(!r.paths.has("04-hld-projects/p/diagrams/blocked.mmd"));
  const none = dg.loadPageDiagrams("04-hld-projects/zzz", [null]);
  assert.deepEqual(none.diagrams, []);
  assert.equal(none.paths.size, 0);
});

test("DiagramList renders each diagram as a mermaid code block under an anchor, escaped", () => {
  const html = renderToStaticMarkup(
    React.createElement(DiagramList, {
      diagrams: [
        { id: "diagram-a", title: "Alpha", source: "graph TD\n  A-->B <x>" },
        { id: "diagram-b", title: "Beta", source: "graph LR" },
      ],
    })
  );
  assert.equal((html.match(/<code class="language-mermaid">/g) || []).length, 2);
  assert.ok(html.includes('id="diagram-a"') && html.includes('id="diagram-b"'));
  assert.ok(html.includes(">Alpha</h3>") && html.includes(">Beta</h3>"));
  assert.ok(html.includes("A--&gt;B &lt;x&gt;"), "source is escaped");
  assert.ok(html.indexOf("Alpha") < html.indexOf("Beta"));
  assert.equal(renderToStaticMarkup(React.createElement(DiagramList, { diagrams: [] })), "");
  // the diagrams are inside the Mermaid enhancer wrapper (a plain div would never be drawn)
  assert.match(html, /^<div data-mermaid-block="1"><div class="space-y-8">/);
  assert.ok(html.indexOf('id="diagram-b"') < html.lastIndexOf("</div></div>"));
  assert.match(read("src/components/content/DiagramList.tsx"), /import \{ MermaidBlock \} from "@\/components\/content\/MermaidBlock"/);
  assert.equal((html.match(/data-mermaid-block/g) || []).length, 1);
});

test("wiring: article pages load their diagrams, render links as anchors and show the section", () => {
  const pages = [
    ["src/app/lld/[project]/page.tsx", "project"],
    ["src/app/hld/[project]/page.tsx", "project"],
    ["src/app/hld-concepts/[concept]/page.tsx", "concept"],
    ["src/app/genai/lld/[project]/page.tsx", "project"],
    ["src/app/genai/hld/[project]/page.tsx", "project"],
    ["src/app/genai/concepts/[concept]/page.tsx", "concept"],
    ["src/app/patterns/[category]/[pattern]/page.tsx", "pattern"],
    ["src/app/case-studies/[study]/page.tsx", "study"],
  ];
  for (const [file] of pages) {
    const s = read(file);
    assert.match(s, /loadPageDiagrams\(/, `${file} loads diagrams`);
    assert.match(s, /diagrams=\{pageDiagrams\.diagrams\}/, `${file} shows diagrams`);
    assert.match(s, /diagramPaths: pageDiagrams\.paths/, `${file} rewrites links to shown diagrams`);
  }
  assert.match(read("src/app/hld/[project]/page.tsx"), /dirs: \[`diagrams\/04-hld-projects\/\$\{project\.fsPath\.split\("\/"\)\.pop\(\)\}`\]/);
  assert.match(read("src/app/patterns/[category]/[pattern]/page.tsx"), /files: \[`diagrams\/patterns\/\$\{pattern\.fsPath\.split\("\/"\)\.slice\(-2\)\.join\("\/"\)\}\.mmd`\]/);
  const article = read("src/components/content/ContentArticlePage.tsx");
  // the wrapper id must not collide with the "## Diagrams" heading id the Markdown renderer generates
  assert.ok(!/id="diagrams"/.test(article), "wrapper id must not be the heading id");
  assert.match(article, /id="page-diagrams"/);
  assert.match(article, /diagrams\.length > 0[\s\S]*<DiagramList diagrams=\{diagrams\}/);
  assert.match(read("src/content/markdown-sections.ts"), /renderPortalMarkdown\(raw, markdownPath, currentRoute, options\)/);
  assert.match(read("src/content/resource-links.ts"), /options\.diagramPaths\?\.has\(repoPath\)/);
  assert.match(read("src/content/static-reveal.ts"), /loadPageDiagrams/);
  assert.match(read("src/app/reveal/solution/[type]/[slug]/page.tsx"), /<DiagramList diagrams=\{reveal\.diagrams\}/);
});

const outDir = path.join(portalRoot, "out");
test("export: every diagram link on the wired pages is an anchor to a diagram on the same page, and every diagram is shown", (t) => {
  if (!fs.existsSync(outDir)) return t.diagnostic("apps/portal/out not built; export check skipped.");
  const repoRoot = path.resolve(portalRoot, "../..");
  const mmd = [];
  const walk = (d) => {
    for (const e of fs.readdirSync(d, { withFileTypes: true })) {
      if (e.name === "node_modules" || e.name.startsWith(".") || e.name === "apps") continue;
      const p = path.join(d, e.name);
      if (e.isDirectory()) walk(p);
      else if (e.name.endsWith(".mmd")) mmd.push(path.relative(repoRoot, p).split(path.sep).join("/"));
    }
  };
  walk(repoRoot);
  const htmlFiles = [];
  const collect = (d) => {
    for (const e of fs.readdirSync(d, { withFileTypes: true })) {
      const p = path.join(d, e.name);
      if (e.isDirectory()) collect(p);
      else if (e.name === "index.html") htmlFiles.push(p);
    }
  };
  collect(outDir);
  const shown = new Set();
  for (const f of htmlFiles) {
    const html = fs.readFileSync(f, "utf-8");
    const ids = new Set([...html.matchAll(/ id="([^"]+)"/g)].map((m) => m[1]));
    const all = [...html.matchAll(/ id="([^"]+)"/g)].map((m) => m[1]);
    const dup = all.filter((x, i) => all.indexOf(x) !== i);
    assert.deepEqual(dup, [], `${path.relative(outDir, f)}: duplicate ids`);
    for (const m of html.matchAll(/<div id="(diagram-[^"]+)" class="scroll-mt-20">/g)) shown.add(m[1]);
    for (const m of html.matchAll(/href="#(diagram-[^"]+)"/g)) assert.ok(ids.has(m[1]), `${path.relative(outDir, f)}: link to missing ${m[1]}`);
  }
  // Not shown on purpose or not yet: unlinked shared component diagrams, one unlinked GenAI diagram,
  // the diagram folder of a case study step 8 removes, and an unlinked top-level diagram.
  const notShown = mmd.filter((p) => !shown.has(dp.diagramId(p))).sort();
  assert.deepEqual(notShown, [
    // The two retired evaluation projects now answer with a pointer page, so their diagram is not shown.
    "06-genai-systems/02-llm-hld-projects/llm-evaluation-safety-platform/diagrams/legacy-to-successor-map.mmd",
    "06-genai-systems/diagrams/tool_call.mmd",
    "case-studies/diagrams/stripe-ledger-engine-architecture.mmd",
    "diagrams/components/cache-layer.mmd",
    "diagrams/components/cdn-network.mmd",
    "diagrams/components/database-cluster.mmd",
    "diagrams/components/load-balancer.mmd",
    "diagrams/components/message-queue.mmd",
  ]);
  assert.ok(mmd.length - notShown.length >= 330);
  const textToSqlReveal = fs.readFileSync(
    path.join(outDir, "reveal/solution/genai-hld/text-to-sql-assistant/index.html"),
    "utf-8"
  );
  for (const diagram of ["diagrams/arch.mmd", "diagrams/corr.mmd", "diagrams/exec.mmd"]) {
    assert.ok(textToSqlReveal.includes(`id=\"${dp.diagramId(diagram)}\"`), `${diagram} is shown on the Text-to-SQL reveal`);
  }
  // The audit's named cases: shared GenAI diagrams linked from concept READMEs now point at the page.
  const concept = fs.readFileSync(path.join(outDir, "genai/concepts/agents-mcp-memory/index.html"), "utf-8");
  assert.ok(concept.includes('href="#diagram-06-genai-systems-diagrams-agent-loop"'));
  assert.ok(concept.includes('<div id="diagram-06-genai-systems-diagrams-agent-loop" class="scroll-mt-20">'));
  assert.ok(!/href="[^"]*\/genai\/"[^>]*>[^<]*agent[^<]*loop/i.test(concept));
  // No .mmd link to GitHub on pages that show diagrams, except the reveal pages (not wired).
  for (const f of htmlFiles) {
    const rel = path.relative(outDir, f);
    if (rel.startsWith("reveal") || rel.startsWith("case-studies/")) continue;
    const html = fs.readFileSync(f, "utf-8");
    assert.ok(!/href="https:\/\/github\.com\/[^"]*\.mmd"/.test(html), `${rel} still links a .mmd to GitHub`);
  }
});

test("registry pin: HLD concepts read INTERVIEW-QA.md, gate completeness on it and expose it", () => {
  const reg = read("src/content/registry.ts");
  const start = reg.indexOf('for (const concept of listDirs("03-hld-concepts"))');
  assert.ok(start > 0);
  const block = reg.slice(start, reg.indexOf("// ---", start));
  assert.ok(block.includes('const interviewQA = checkDoc(base, "INTERVIEW-QA.md");'));
  assert.ok(block.includes('status: theory && interviewQA ? "complete" : "coming-soon"'));
  assert.match(block, /docs: \{\s*theory,\s*interviewQA,\s*supplemental: conceptSupplementalDocs\(concept, base\),\s*\}/);
});

test("diagramId collapses runs of separators and trims the ends", () => {
  assert.equal(dp.diagramId("a/_b__c/d.mmd"), "diagram-a-b-c-d");
  assert.equal(dp.diagramId("_a/b_.mmd"), "diagram-a-b");
});

test("loadPageDiagrams reads every content root and nothing else", () => {
  const roots = ["01-design-patterns", "02-lld-projects", "03-hld-concepts", "04-hld-projects", "05-coding-problems", "06-genai-systems", "case-studies", "diagrams"];
  for (const root of roots) put(`${root}/rootcheck/x.mmd`, "graph R");
  put("docs/rootcheck/x.mmd", "graph NO");
  put("apps/rootcheck/x.mmd", "graph NO");
  const files = [...roots, "docs", "apps"].map((r) => `${r}/rootcheck/x.mmd`);
  const r = dg.loadPageDiagrams("nothing/here", [], { files });
  assert.deepEqual(r.diagrams.map((d) => d.path), roots.map((x) => `${x}/rootcheck/x.mmd`));
});

test("loadPageDiagrams sorts a diagram folder by name whatever order the filesystem lists it in", () => {
  put("04-hld-projects/sortcheck/diagrams/c.mmd", "graph C");
  put("04-hld-projects/sortcheck/diagrams/a.mmd", "graph A");
  put("04-hld-projects/sortcheck/diagrams/b.mmd", "graph B");
  const real = fs.readdirSync;
  fs.readdirSync = (...args) => [...real(...args)].reverse();
  try {
    const r = dg.loadPageDiagrams("04-hld-projects/sortcheck", []);
    assert.deepEqual(r.diagrams.map((d) => d.title), ["A", "B", "C"]);
  } finally {
    fs.readdirSync = real;
  }
});
import "./require-export.mjs";
