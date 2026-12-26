import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

// Audit rows P1-CODING-01-F10 and P1-CODING-02-F05..F12: /coding/<topic> rendered only
// README.md, so each topic's PROBLEMS.md and its Java/Python solutions stayed on GitHub.
const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const repoRoot = path.resolve(portalRoot, "../..");
const codingRoot = path.join(repoRoot, "05-coding-problems");

const compile = (src) =>
  ts.transpileModule(src, {
    compilerOptions: { module: ts.ModuleKind.ES2022, target: ts.ScriptTarget.ES2022 },
  }).outputText;

const readSrc = (rel) => fs.readFileSync(path.join(portalRoot, rel), "utf-8");

/** Numbered topic folders: 05-coding-problems/01-two-pointers .. 17-union-find. */
const topicDirs = fs
  .readdirSync(codingRoot, { withFileTypes: true })
  .filter((e) => e.isDirectory() && /^\d\d-/.test(e.name))
  .map((e) => e.name)
  .sort();

// --- part 1: how one page is assembled (collaborators stubbed) ---------------

function loadAssembly(stubs) {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), "portal-codingtopic-"));
  test.after(() => fs.rmSync(dir, { recursive: true, force: true }));
  fs.writeFileSync(path.join(dir, "files.json"), JSON.stringify(stubs.files));
  fs.writeFileSync(
    path.join(dir, "loader.mjs"),
    `import fs from "node:fs";
const files = JSON.parse(fs.readFileSync(new URL("./files.json", import.meta.url), "utf-8"));
export function loadFile(p) { return Object.prototype.hasOwnProperty.call(files, p) ? files[p] : null; }
export function listMarkdownFiles(dir) { return Object.keys(files).filter((p) => p.startsWith(dir + "/")).map((p) => p.slice(dir.length + 1)).filter((p) => !p.includes("/")); }\n`
  );
  fs.writeFileSync(
    path.join(dir, "portal-markdown.mjs"),
    `export async function renderPortalMarkdown(content, file, route) {
  return { html: '<div data-file="' + file + '" data-route="' + route + '">' + content + "</div>" };
}\n`
  );
  fs.writeFileSync(
    path.join(dir, "code-files.mjs"),
    `export const calls = [];
export function loadCodeBundle(folder) { calls.push(folder); return [{ id: "java", label: "Java", groups: [] }]; }\n`
  );
  fs.writeFileSync(
    path.join(dir, "source-provenance.mjs"),
    `export const blocked = new Set(${JSON.stringify(stubs.blocked ?? [])});
export function isBlockedBySourceProvenance(p) { return blocked.has(p); }\n`
  );
  fs.writeFileSync(path.join(dir, "slug-title.mjs"), `export function slugToTitle(value) { return value.replace(/-/g, " ").replace(/\\b\\w/g, (c) => c.toUpperCase()); }\n`);
  const src = readSrc("src/content/coding-topic.ts")
    .replace(/"\.\/loader"/g, '"./loader.mjs"')
    .replace(/"\.\/portal-markdown"/g, '"./portal-markdown.mjs"')
    .replace(/"\.\/code-files"/g, '"./code-files.mjs"')
    .replace(/"\.\/source-provenance"/g, '"./source-provenance.mjs"');
  const resolvedSrc = src.replace(/"@\/lib\/slug-title"/g, '"./slug-title.mjs"');
  fs.writeFileSync(path.join(dir, "coding-topic.mjs"), compile(resolvedSrc));
  return {
    dir,
    module: import(pathToFileURL(path.join(dir, "coding-topic.mjs")).href),
    codeFiles: import(pathToFileURL(path.join(dir, "code-files.mjs")).href),
  };
}

const TOPIC = {
  id: "coding-08-dfs",
  title: "08 Dfs",
  category: "coding-topic",
  difficulty: "beginner",
  href: "/coding/08-dfs",
  status: "complete",
  fsPath: "05-coding-problems/08-dfs",
  topic: "08-dfs",
  markdownFile: "05-coding-problems/08-dfs/README.md",
  problemsFile: "05-coding-problems/08-dfs/PROBLEMS.md",
};

test("a topic page renders the README, then its PROBLEMS.md, plus its code", async () => {
  const harness = loadAssembly({
    files: {
      [TOPIC.markdownFile]: "# Pattern 08\n\nTheory text.",
      [TOPIC.problemsFile]: "# DFS Problems\n\n## 1. Maximum Depth of Binary Tree",
    },
  });
  const { loadCodingTopicContent } = await harness.module;
  const { calls } = await harness.codeFiles;
  const page = await loadCodingTopicContent(TOPIC);

  assert.equal(page.sections.length, 2);
  assert.equal(page.sections[0].label, undefined, "README keeps the unlabelled lead section");
  assert.match(page.sections[0].html, /Theory text/);
  assert.equal(page.sections[1].label, undefined, "PROBLEMS.md keeps its own title as the heading");
  assert.match(page.sections[1].html, /Maximum Depth of Binary Tree/);
  assert.match(page.sections[1].html, /data-file="05-coding-problems\/08-dfs\/PROBLEMS.md"/);
  assert.match(page.sections[1].html, /data-route="\/coding\/08-dfs"/, "links resolve for the topic route");
  assert.deepEqual(calls, ["05-coding-problems/08-dfs"], "code comes from the topic folder");
  assert.equal(page.codeFiles.length, 1);
});

test("a coding pack topic page embeds every numbered walkthrough in order", async () => {
  const files = {
    [TOPIC.markdownFile]: "# Pack",
    [TOPIC.problemsFile]: "# Problems",
    "05-coding-problems/08-dfs/01-overview.md": "# Overview\n\nWalkthrough one.",
    "05-coding-problems/08-dfs/02-tree-traversal.md": "# Traversal\n\nWalkthrough two.",
  };
  const harness = loadAssembly({ files });
  const { loadCodingTopicContent } = await harness.module;
  const page = await loadCodingTopicContent(TOPIC);

  assert.deepEqual(page.sections.map((section) => section.label), [
    undefined,
    undefined,
    "01 Overview",
    "02 Tree Traversal",
  ]);
  assert.match(page.sections[2].html, /Walkthrough one/);
  assert.match(page.sections[3].html, /Walkthrough two/);
});

test("a topic with no PROBLEMS.md keeps a single section and no Problems heading", async () => {
  const harness = loadAssembly({
    files: { [TOPIC.markdownFile]: "# Pattern\n\nTheory only." },
  });
  const { loadCodingTopicContent } = await harness.module;
  const page = await loadCodingTopicContent({ ...TOPIC, problemsFile: null });
  assert.equal(page.sections.length, 1);
  assert.equal(page.sections[0].label, undefined);
});

test("a PROBLEMS.md the provenance ledger blocks is left off the page", async () => {
  const harness = loadAssembly({
    files: {
      [TOPIC.markdownFile]: "# Pattern",
      [TOPIC.problemsFile]: "# DFS Problems",
    },
    blocked: [TOPIC.problemsFile],
  });
  const { loadCodingTopicContent } = await harness.module;
  const page = await loadCodingTopicContent(TOPIC);
  assert.equal(page.sections.length, 1);
});

test("a listed PROBLEMS.md that is missing on disk is skipped, not rendered empty", async () => {
  const harness = loadAssembly({ files: { [TOPIC.markdownFile]: "# Pattern" } });
  const { loadCodingTopicContent } = await harness.module;
  const page = await loadCodingTopicContent(TOPIC);
  assert.equal(page.sections.length, 1);
});

test("problems still render when the topic has no README yet", async () => {
  const harness = loadAssembly({
    files: { [TOPIC.problemsFile]: "# DFS Problems\n\n## 1. Maximum Depth" },
  });
  const { loadCodingTopicContent } = await harness.module;
  const page = await loadCodingTopicContent(TOPIC);
  assert.equal(page.sections.length, 1);
  assert.match(page.sections[0].html, /Maximum Depth/);
});

// --- part 1b: the registry hands each topic its PROBLEMS.md ------------------

/** Compiles the portal's src tree into one temp dir and resolves "@/x" imports there. */
function buildPortalModules() {
  // Inside node_modules so the compiled modules resolve the portal's real packages.
  const dir = fs.mkdtempSync(path.join(portalRoot, "node_modules", ".tmp-codingregistry-"));
  test.after(() => fs.rmSync(dir, { recursive: true, force: true }));
  const srcRoot = path.join(portalRoot, "src");
  const files = [];
  const walk = (d) => {
    for (const entry of fs.readdirSync(d, { withFileTypes: true })) {
      const full = path.join(d, entry.name);
      if (entry.isDirectory()) walk(full);
      else if (/\.tsx?$/.test(entry.name)) files.push(full);
    }
  };
  walk(srcRoot);

  for (const file of files) {
    const rel = path.relative(srcRoot, file).split(path.sep).join("/");
    const outRel = rel.replace(/\.tsx?$/, ".mjs");
    const outPath = path.join(dir, outRel);
    fs.mkdirSync(path.dirname(outPath), { recursive: true });
    const src = fs
      .readFileSync(file, "utf-8")
      .replace(/(from\s+|import\()"(@\/|\.{1,2}\/)([^"]+)"/g, (whole, prefix, kind, spec) => {
        const target =
          kind === "@/" ? spec : path.posix.join(path.posix.dirname(rel), spec);
        const clean = target.replace(/\.(tsx?|jsx?)$/, "");
        const relative = path.posix.relative(
          path.posix.dirname(rel),
          `${clean}.mjs`
        );
        return `${prefix}"${relative.startsWith(".") ? relative : `./${relative}`}"`;
      });
    fs.writeFileSync(
      outPath,
      ts.transpileModule(src, {
        compilerOptions: {
          module: ts.ModuleKind.ES2022,
          target: ts.ScriptTarget.ES2022,
          jsx: ts.JsxEmit.ReactJSX,
        },
      }).outputText
    );
  }
  return dir;
}

test("the registry gives every numbered coding topic its PROBLEMS.md", async () => {
  const dir = buildPortalModules();
  const { buildRegistry } = await import(
    pathToFileURL(path.join(dir, "content/registry.mjs")).href
  );
  const { codingTopics } = buildRegistry();
  const byTopic = new Map(codingTopics.map((topic) => [topic.topic, topic]));

  for (const topic of topicDirs) {
    const entry = byTopic.get(topic);
    assert.ok(entry, `${topic}: in the registry`);
    assert.equal(
      entry.problemsFile,
      `05-coding-problems/${topic}/PROBLEMS.md`,
      `${topic}: problemsFile points at its PROBLEMS.md`
    );
  }
});

// --- part 2: the real solution files reach the page -------------------------

test("every numbered coding topic exposes Java and Python solutions and tests", async () => {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), "portal-codingcode-"));
  test.after(() => fs.rmSync(dir, { recursive: true, force: true }));
  fs.writeFileSync(
    path.join(dir, "safe-content.mjs"),
    `import fs from "node:fs";
import path from "node:path";
export const REPO_ROOT = ${JSON.stringify(repoRoot)};
export function resolveRepoDirectoryPath(rel) {
  const p = path.join(REPO_ROOT, rel);
  return fs.existsSync(p) && fs.statSync(p).isDirectory() ? p : null;
}
export function resolveRepoMarkdownPath(rel) {
  const p = path.join(REPO_ROOT, rel);
  return fs.existsSync(p) && fs.statSync(p).isFile() ? p : null;
}\n`
  );
  fs.writeFileSync(
    path.join(dir, "source-provenance.mjs"),
    `export function isBlockedBySourceProvenance() { return false; }\n`
  );
  const src = readSrc("src/content/code-files.ts")
    .replace(/"\.\/safe-content"/g, '"./safe-content.mjs"')
    .replace(/"\.\/source-provenance"/g, '"./source-provenance.mjs"');
  fs.writeFileSync(path.join(dir, "code-files.mjs"), compile(src));
  const { loadCodeBundle } = await import(pathToFileURL(path.join(dir, "code-files.mjs")).href);

  assert.ok(topicDirs.length >= 17, `found the numbered topic folders (${topicDirs.join(", ")})`);
  for (const topic of topicDirs) {
    const languages = loadCodeBundle(`05-coding-problems/${topic}`);
    const ids = languages.map((l) => l.id);
    assert.deepEqual(ids, ["java", "python"], `${topic}: Java and Python both present`);

    const java = languages[0];
    const python = languages[1];
    const javaFiles = java.groups.flatMap((g) => g.files.map((f) => f.name));
    const pythonFiles = python.groups.flatMap((g) => g.files.map((f) => f.name));
    assert.ok(javaFiles.includes("Solutions.java"), `${topic}: Solutions.java`);
    assert.ok(javaFiles.includes("SolutionsTest.java"), `${topic}: SolutionsTest.java`);
    assert.ok(pythonFiles.includes("solutions.py"), `${topic}: solutions.py`);
    assert.ok(pythonFiles.includes("test_solutions.py"), `${topic}: test_solutions.py`);
    for (const lang of languages) {
      for (const group of lang.groups) {
        assert.ok(group.files.length > 0, `${topic}/${lang.id}: no empty group`);
        for (const file of group.files) {
          assert.ok(file.code.trim().length > 0, `${topic}/${lang.id}/${file.name}: code is not empty`);
        }
      }
    }
  }
});

// --- part 3: PROBLEMS.md renders as real content, not raw Markdown ----------

test("every numbered topic has a PROBLEMS.md whose problems render as content, not raw Markdown", async () => {
  // Inside node_modules so the transpiled module resolves the portal's real Markdown packages.
  const dir = fs.mkdtempSync(path.join(portalRoot, "node_modules", ".tmp-codingmd-"));
  test.after(() => fs.rmSync(dir, { recursive: true, force: true }));
  fs.writeFileSync(
    path.join(dir, "safe-content.mjs"),
    compile(readSrc("src/content/safe-content.ts")).replace(
      "process.cwd()",
      JSON.stringify(portalRoot)
    )
  );
  fs.writeFileSync(
    path.join(dir, "loader.mjs"),
    compile(readSrc("src/content/loader.ts")).replace(/from "\.\/safe-content"/g, 'from "./safe-content.mjs"')
  );
  const { renderMarkdown } = await import(pathToFileURL(path.join(dir, "loader.mjs")).href);

  for (const topic of topicDirs) {
    const file = `05-coding-problems/${topic}/PROBLEMS.md`;
    const raw = fs.readFileSync(path.join(repoRoot, file), "utf-8");
    // Two shapes ship today: "## 1. Title" (also "## Problem 1: Title", "## Title")
    // and 04-stacks' numbered list of bold titles.
    const problemTitles = [
      ...[...raw.matchAll(/^##\s+(?:\d+\.\s*|Problem\s+\d+:\s*)?(.+?)\s*$/gm)].map((m) => m[1]),
      ...[...raw.matchAll(/^\d+\.\s+\*\*(.+?)\*\*\s*$/gm)].map((m) => m[1]),
    ];
    assert.ok(problemTitles.length > 0, `${topic}: PROBLEMS.md lists problems`);

    const { html } = await renderMarkdown(raw);
    for (const title of problemTitles) {
      assert.ok(html.includes(title), `${topic}: "${title}" rendered`);
    }
    assert.ok(!html.includes("**"), `${topic}: no raw bold Markdown left`);
    assert.ok(!html.includes("*Summary*"), `${topic}: no raw italic Markdown left`);
    assert.ok(!/\](\.\.\/)/.test(html), `${topic}: Practice links became anchors`);
    assert.ok(html.includes("problem-bank/"), `${topic}: Practice links keep their target`);
  }
});
