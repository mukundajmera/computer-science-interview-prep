import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { createRequire } from "node:module";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const dir = fs.mkdtempSync(path.join(portalRoot, ".tmp-codetabs-"));
const repo = fs.mkdtempSync(path.join(os.tmpdir(), "portal-coderepo-"));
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

// Stubs for the two modules code-files.ts imports: a temp repo root, and a blocked-path list.
fs.writeFileSync(
  path.join(dir, "safe-content.mjs"),
  `import fs from "fs"; import path from "path";
export const REPO_ROOT = ${JSON.stringify(repo)};
export function resolveRepoDirectoryPath(rel) { const p = path.join(REPO_ROOT, rel); return fs.existsSync(p) && fs.statSync(p).isDirectory() ? p : null; }\n`
);
fs.writeFileSync(
  path.join(dir, "source-provenance.mjs"),
  `export const blocked = new Set(); export function isBlockedBySourceProvenance(p) { return blocked.has(p); }\n`
);
fs.writeFileSync(
  path.join(dir, "code-files.mjs"),
  compile(read("src/content/code-files.ts")).replace('"./safe-content"', '"./safe-content.mjs"').replace('"./source-provenance"', '"./source-provenance.mjs"')
);
fs.writeFileSync(path.join(dir, "code-tabs.mjs"), compile(read("src/components/content/CodeTabs.tsx")).replace(/^import type.*$/m, ""));
const code = await import(pathToFileURL(path.join(dir, "code-files.mjs")).href);
const prov = await import(pathToFileURL(path.join(dir, "source-provenance.mjs")).href);
const { CodeTabs } = await import(pathToFileURL(path.join(dir, "code-tabs.mjs")).href);

test("groupLabel turns folder names into tab labels", () => {
  assert.equal(code.groupLabel("v1-basic"), "v1 basic");
  assert.equal(code.groupLabel("v3-optimized"), "v3 optimized");
  assert.equal(code.groupLabel("v2_extended"), "v2 extended");
  assert.equal(code.groupLabel("tests"), "Tests");
  assert.equal(code.groupLabel("models"), "models");
});

test("groupCodeFiles orders versions numerically, then others, then tests, and drops empty files", () => {
  const files = [
    { path: "tests/v1_basic/AT.java", code: "t" },
    { path: "v10-x/A.java", code: "a" },
    { path: "v2-extended/B.java", code: "b" },
    { path: "v1-basic/models/M.java", code: "m" },
    { path: "v1-basic/A.java", code: "a" },
    { path: "v1-basic/__init__.py", code: "  \n" },
    { path: "common/C.java", code: "c" },
    { path: "Top.java", code: "x" },
  ];
  const groups = code.groupCodeFiles(files);
  assert.deepEqual(groups.map((g) => g.id), ["v1-basic", "v2-extended", "v10-x", "common", "source", "tests"]);
  assert.equal(groups[4].label, "Source");
  assert.deepEqual(groups[0].files.map((f) => f.name), ["A.java", "models/M.java"]);
  assert.deepEqual(groups[5].files.map((f) => f.name), ["v1_basic/AT.java"]);
  assert.deepEqual(code.groupCodeFiles([{ path: "v1-basic/__init__.py", code: "" }]), []);
});

test("loadCodeBundle reads java and python, skips caches, other extensions, dot files and blocked paths", () => {
  const w = (rel, text) => {
    fs.mkdirSync(path.dirname(path.join(repo, rel)), { recursive: true });
    fs.writeFileSync(path.join(repo, rel), text);
  };
  w("p/java/v1-basic/A.java", "class A {}");
  w("p/java/v1-basic/notes.txt", "no");
  w("p/java/tests/v1_basic/ATest.java", "class ATest {}");
  w("p/java/v1-basic/Secret.java", "class Secret {}");
  w("p/python/v1-basic/a.py", "x = 1");
  w("p/python/v1-basic/__pycache__/a.cpython.py", "junk");
  w("p/python/v1-basic/.hidden.py", "junk");
  w("p/python/v1-basic/__init__.py", "");
  w("q/java/v1-basic/Only.java", "class Only {}");
  w("empty/readme.md", "x");
  w("r/java/v1-basic/E.java", "");
  w("r/python/v1-basic/a.py", "y = 2");
  prov.blocked.add("p/java/v1-basic/Secret.java");
  const p = code.loadCodeBundle("p");
  assert.deepEqual(p.map((l) => [l.id, l.label]), [["java", "Java"], ["python", "Python"]]);
  assert.deepEqual(p[0].groups.map((g) => [g.id, g.files.map((f) => f.name)]), [
    ["v1-basic", ["A.java"]],
    ["tests", ["v1_basic/ATest.java"]],
  ]);
  assert.equal(p[0].groups[0].files[0].code, "class A {}");
  assert.deepEqual(p[1].groups.map((g) => [g.id, g.files.map((f) => f.name)]), [["v1-basic", ["a.py"]]]);
  assert.deepEqual(code.loadCodeBundle("q").map((l) => l.id), ["java"]);
  assert.deepEqual(code.loadCodeBundle("r").map((l) => l.id), ["python"], "a language of only empty files is left out");
  assert.deepEqual(code.loadCodeBundle("empty"), []);
  assert.deepEqual(code.loadCodeBundle("missing"), []);
});

test("CodeTabs renders every file, the first language and version active, ids resolvable", () => {
  const languages = [
    { id: "java", label: "Java", groups: [
      { id: "v1-basic", label: "v1 basic", files: [{ name: "A.java", code: "class <A> {}" }] },
      { id: "tests", label: "Tests", files: [{ name: "T.java", code: "t" }] },
    ] },
    { id: "python", label: "Python", groups: [{ id: "v1-basic", label: "v1 basic", files: [{ name: "a.py", code: "x = 1" }] }] },
  ];
  const html = renderToStaticMarkup(React.createElement(CodeTabs, { languages }));
  assert.equal((html.match(/role="tab"[^>]*>/g) || []).length, 5, "2 language tabs + 3 version tabs");
  assert.equal((html.match(/<pre/g) || []).length, 3);
  assert.ok(html.includes("class &lt;A&gt; {}"), "code is escaped");
  const hiddenPanels = (html.match(/role="tabpanel"[^>]*hidden/g) || []).length;
  assert.equal(hiddenPanels, 2, "the python panel and the java tests panel are hidden");
  const ids = [...html.matchAll(/ id="([^"]+)"/g)].map((m) => m[1]);
  assert.equal(new Set(ids).size, ids.length, "ids are unique");
  for (const m of html.matchAll(/aria-controls="([^"]+)"/g)) assert.ok(ids.includes(m[1]), `${m[1]} exists`);
  assert.deepEqual(
    [...html.matchAll(/role="tab"[^>]*aria-selected="(true|false)"/g)].map((m) => m[1]),
    ["true", "false", "true", "false", "true"]
  );
  assert.equal(renderToStaticMarkup(React.createElement(CodeTabs, { languages: [] })), "");
});

test("wiring: LLD, HLD project, HLD concept, pattern and GenAI pages load their folder's code; the article page renders it", () => {
  for (const [file, v] of [["src/app/lld/[project]/page.tsx", "project"], ["src/app/hld/[project]/page.tsx", "project"], ["src/app/hld-concepts/[concept]/page.tsx", "concept"], ["src/app/patterns/[category]/[pattern]/page.tsx", "pattern"], ["src/app/genai/lld/[project]/page.tsx", "project"], ["src/app/genai/hld/[project]/page.tsx", "project"], ["src/app/genai/concepts/[concept]/page.tsx", "concept"]]) {
    const page = read(file);
    assert.ok(page.includes(`codeFiles={loadCodeBundle(${v}.fsPath)}`), `${file} passes its folder's code`);
    assert.match(page, /import \{ loadCodeBundle \} from "@\/content\/code-files"/);
  }
  assert.match(read("src/app/lld/[project]/page.tsx"), /key: "strongAnswer"/);
  assert.match(read("src/app/hld/[project]/page.tsx"), /key: "strongAnswer"/);
  const article = read("src/components/content/ContentArticlePage.tsx");
  assert.match(article, /codeFiles\.length > 0[\s\S]*<CodeTabs languages=\{codeFiles\}/);
});

const outDir = path.join(portalRoot, "out");
test("export: every pattern page shows all of its non-empty Java and Python files", (t) => {
  if (!fs.existsSync(outDir)) return t.diagnostic("apps/portal/out not built; export check skipped.");
  const root = path.resolve(portalRoot, "../..", "01-design-patterns");
  const count = (d, ext) => {
    let n = 0;
    if (!fs.existsSync(d)) return 0;
    for (const e of fs.readdirSync(d, { withFileTypes: true })) {
      if (e.name.startsWith(".") || e.name === "__pycache__") continue;
      const p = path.join(d, e.name);
      if (e.isDirectory()) n += count(p, ext);
      else if (e.name.endsWith(ext) && fs.readFileSync(p, "utf-8").trim()) n++;
    }
    return n;
  };
  let checked = 0;
  for (const cat of ["creational", "structural", "behavioral"]) {
    for (const slug of fs.readdirSync(path.join(root, cat), { withFileTypes: true }).filter((e) => e.isDirectory()).map((e) => e.name)) {
      const f = path.join(outDir, "patterns", cat, slug, "index.html");
      if (!fs.existsSync(f)) continue;
      const html = fs.readFileSync(f, "utf-8");
      const base = path.join(root, cat, slug);
      const expected = count(path.join(base, "java"), ".java") + count(path.join(base, "python"), ".py");
      assert.equal((html.match(/<h4 class="font-mono/g) || []).length, expected, `${cat}/${slug} files shown`);
      assert.equal(html.includes('<h2 class="mb-6 text-xl font-bold text-gray-800">Code</h2>'), expected > 0, `${cat}/${slug} Code heading`);
      checked++;
    }
  }
  assert.ok(checked >= 20, `only ${checked} pattern pages checked`);
});

test("export: every LLD, HLD project and HLD concept page shows all of its non-empty Java and Python files", (t) => {
  if (!fs.existsSync(outDir)) return t.diagnostic("apps/portal/out not built; export check skipped.");
  const count = (d, ext) => {
    let n = 0;
    if (!fs.existsSync(d)) return 0;
    for (const e of fs.readdirSync(d, { withFileTypes: true })) {
      if (e.name.startsWith(".") || e.name === "__pycache__") continue;
      const p = path.join(d, e.name);
      if (e.isDirectory()) n += count(p, ext);
      else if (e.name.endsWith(ext) && fs.readFileSync(p, "utf-8").trim()) n++;
    }
    return n;
  };
  const targets = [["02-lld-projects", "lld", 50], ["04-hld-projects", "hld", 40], ["03-hld-concepts", "hld-concepts", 40]];
  for (const [folder, route, min] of targets) {
    const root = path.resolve(portalRoot, "../..", folder);
    let checked = 0;
    let withCode = 0;
    for (const slug of fs.readdirSync(root, { withFileTypes: true }).filter((e) => e.isDirectory()).map((e) => e.name)) {
      const f = path.join(outDir, route, slug, "index.html");
      if (!fs.existsSync(f)) continue;
      const html = fs.readFileSync(f, "utf-8");
      const expected = count(path.join(root, slug, "java"), ".java") + count(path.join(root, slug, "python"), ".py");
      const shown = (html.match(/<h4 class="font-mono/g) || []).length;
      assert.equal(shown, expected, `${route}/${slug}: ${shown} files shown, ${expected} on disk`);
      assert.equal(html.includes('<h2 class="mb-6 text-xl font-bold text-gray-800">Code</h2>'), expected > 0, `${route}/${slug} Code heading`);
      if (expected > 0) withCode++;
      checked++;
    }
    assert.ok(checked >= min, `only ${checked} ${route} pages checked`);
    assert.ok(withCode >= min - 10, `only ${withCode} ${route} pages have code`);
  }
});

test("wiring: GenAI LLD and HLD pages render the depth documents the registry now carries", () => {
  const reg = read("src/content/registry.ts");
  const lld = read("src/app/genai/lld/[project]/page.tsx");
  const hld = read("src/app/genai/hld/[project]/page.tsx");
  const docs = [
    ["walkthrough", "CODE-WALKTHROUGH.md", lld, "lld"], ["rubric", "RUBRIC.md", lld, "lld"], ["pitfalls", "PITFALLS.md", lld, "lld"], ["followUps", "FOLLOW-UPS.md", lld, "lld"],
    ["rubric", "RUBRIC.md", hld, "hld"], ["pitfalls", "PITFALLS.md", hld, "hld"], ["followUps", "FOLLOW-UPS.md", hld, "hld"],
    ["comparison", "COMPARISON.md", hld, "hld"], ["strongAnswer", "STRONG-ANSWER.md", hld, "hld"],
  ];
  for (const [key, file, page, kind] of docs) {
    assert.ok(page.includes(`key: "${key}"`), `${kind} page renders ${key}`);
    const block = reg.slice(reg.indexOf(`href: \`/genai/${kind}/`), reg.indexOf("// ---", reg.indexOf(`href: \`/genai/${kind}/`)));
    assert.ok(block.includes(`${key}: checkDoc(base, "${file}")`), `registry reads ${file} for genai ${kind}`);
  }
  assert.match(lld, /moreSections=\{depthTabs\}/);
  assert.match(hld, /moreSections=\{depthTabs\}/);
});

test("export: GenAI LLD, HLD and concept pages show every document and code file on disk", (t) => {
  if (!fs.existsSync(outDir)) return t.diagnostic("apps/portal/out not built; export check skipped.");
  const base = path.resolve(portalRoot, "../..", "06-genai-systems");
  const labels = {
    "CODE-WALKTHROUGH.md": "Code Walkthrough", "RUBRIC.md": "📊 Scoring Rubric", "PITFALLS.md": "⚠️ Common Pitfalls",
    "FOLLOW-UPS.md": "🔄 Follow-Up Variants", "COMPARISON.md": "🆚 Comparison with Similar Systems", "STRONG-ANSWER.md": "✅ Strong Answer Outline",
  };
  const count = (d, ext) => {
    let n = 0;
    if (!fs.existsSync(d)) return 0;
    for (const e of fs.readdirSync(d, { withFileTypes: true })) {
      if (e.name.startsWith(".") || e.name === "__pycache__") continue;
      const p = path.join(d, e.name);
      if (e.isDirectory()) n += count(p, ext);
      else if (e.name.endsWith(ext) && fs.readFileSync(p, "utf-8").trim()) n++;
    }
    return n;
  };
  const dirs = (d) => fs.readdirSync(d, { withFileTypes: true }).filter((e) => e.isDirectory()).map((e) => e.name);
  let pages = 0;
  let docsChecked = 0;
  for (const [folder, route, hasDocs] of [["01-llm-lld-projects", "lld", true], ["02-llm-hld-projects", "hld", true], ["00-concepts", "concepts", false]]) {
    for (const slug of dirs(path.join(base, folder))) {
      const f = path.join(outDir, "genai", route, slug, "index.html");
      if (!fs.existsSync(f)) continue;
      const html = fs.readFileSync(f, "utf-8");
      const dir = path.join(base, folder, slug);
      const expected = count(path.join(dir, "java"), ".java") + count(path.join(dir, "python"), ".py");
      assert.equal((html.match(/<h4 class="font-mono/g) || []).length, expected, `genai/${route}/${slug} code files`);
      if (hasDocs) {
        for (const [file, label] of Object.entries(labels)) {
          const onPage = html.includes(`>${label}</h2>`);
          const onDisk = fs.existsSync(path.join(dir, file));
          const allowed = route === "lld" ? file !== "COMPARISON.md" && file !== "STRONG-ANSWER.md" : file !== "CODE-WALKTHROUGH.md";
          assert.equal(onPage, onDisk && allowed, `genai/${route}/${slug}: ${label} on page=${onPage}, on disk=${onDisk}`);
          if (onPage) docsChecked++;
        }
      }
      pages++;
    }
  }
  assert.ok(pages >= 40, `only ${pages} pages checked`);
  assert.ok(docsChecked >= 100, `only ${docsChecked} documents checked`);
});
