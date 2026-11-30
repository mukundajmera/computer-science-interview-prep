import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

const repoRoot = path.resolve(
  path.dirname(fileURLToPath(import.meta.url)),
  "..",
  "..",
  ".."
);

async function importLearningMetadata() {
  const outputRoot = fs.mkdtempSync(
    path.join(os.tmpdir(), "portal-learning-metadata-test-")
  );
  const modulePath = fileURLToPath(
    new URL("../src/content/learning-metadata.ts", import.meta.url)
  );
  const source = fs.readFileSync(modulePath, "utf-8");
  const transpiled = ts.transpileModule(source, {
    compilerOptions: {
      esModuleInterop: true,
      module: ts.ModuleKind.ES2022,
      target: ts.ScriptTarget.ES2022,
    },
  });
  const outFile = path.join(outputRoot, "learning-metadata.mjs");
  fs.writeFileSync(outFile, transpiled.outputText);
  return import(pathToFileURL(outFile).href);
}

test("pages without frontmatter parse to null", async () => {
  const { parseLearningFrontmatter } = await importLearningMetadata();
  assert.equal(parseLearningFrontmatter("# Title\n\nBody text.\n"), null);
  assert.equal(parseLearningFrontmatter(""), null);
});

test("unterminated frontmatter block parses to null", async () => {
  const { parseLearningFrontmatter } = await importLearningMetadata();
  assert.equal(parseLearningFrontmatter("---\nminutes: 10\n# no close\n"), null);
});

test("full frontmatter block parses every learning key", async () => {
  const { parseLearningFrontmatter } = await importLearningMetadata();
  const doc = [
    "---",
    "minutes: 25",
    "difficulty: 2",
    "prerequisites:",
    "  - 00-theory/complexity-analysis/big-o-notation.md",
    "tags:",
    "  - caching",
    "  - hld",
    "---",
    "# Caching",
    "",
  ].join("\n");
  assert.deepEqual(parseLearningFrontmatter(doc), {
    minutes: 25,
    difficulty: 2,
    prerequisites: ["00-theory/complexity-analysis/big-o-notation.md"],
    tags: ["caching", "hld"],
  });
});

test("inline lists parse", async () => {
  const { parseLearningFrontmatter } = await importLearningMetadata();
  const doc = "---\nminutes: 5\ntags: [a, b]\n---\n# T\n";
  assert.deepEqual(parseLearningFrontmatter(doc), { minutes: 5, tags: ["a", "b"] });
});

test("unknown keys are ignored and out-of-range difficulty is dropped", async () => {
  const { parseLearningFrontmatter } = await importLearningMetadata();
  const doc = "---\nauthor: someone\ndifficulty: 9\nminutes: 10\n---\n# T\n";
  assert.deepEqual(parseLearningFrontmatter(doc), { minutes: 10 });
});

test("frontmatter with no learning keys parses to null", async () => {
  const { parseLearningFrontmatter } = await importLearningMetadata();
  assert.equal(parseLearningFrontmatter("---\ntitle: x\n---\n# T\n"), null);
});

test("seeded anchor pages carry valid metadata and existing prerequisites", async () => {
  const { parseLearningFrontmatter } = await importLearningMetadata();
  const seeded = [];
  const walk = (dir) => {
    for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
      if (entry.name.startsWith(".") || entry.name === "node_modules") continue;
      const full = path.join(dir, entry.name);
      if (entry.isDirectory()) walk(full);
      else if (entry.name.endsWith(".md")) seeded.push(full);
    }
  };
  for (const root of [
    "00-theory",
    "01-design-patterns",
    "02-lld-projects",
    "03-hld-concepts",
    "04-hld-projects",
    "05-coding-problems",
    "06-genai-systems",
    "case-studies",
  ]) {
    walk(path.join(repoRoot, root));
  }

  let withMeta = 0;
  const graph = new Map();
  for (const file of seeded) {
    const rel = path.relative(repoRoot, file).split(path.sep).join("/");
    const meta = parseLearningFrontmatter(fs.readFileSync(file, "utf-8"));
    if (!meta) continue;
    withMeta += 1;
    assert.ok(
      Number.isInteger(meta.minutes) && meta.minutes > 0,
      `${rel}: minutes must be a positive int`
    );
    assert.ok(
      [1, 2, 3].includes(meta.difficulty),
      `${rel}: difficulty must be 1..3`
    );
    for (const pre of meta.prerequisites ?? []) {
      assert.ok(
        fs.existsSync(path.join(repoRoot, pre)),
        `${rel}: prerequisite does not exist: ${pre}`
      );
    }
    graph.set(rel, meta.prerequisites ?? []);
  }

  assert.ok(withMeta >= 8, "expected at least one seeded page per section");

  // Cycle detection over the prerequisite graph
  const state = new Map();
  const visit = (node, stack) => {
    const s = state.get(node);
    if (s === "done") return;
    assert.notEqual(s, "visiting", `cycle at ${node}: ${stack.join(" -> ")}`);
    state.set(node, "visiting");
    for (const next of graph.get(node) ?? []) {
      if (graph.has(next)) visit(next, [...stack, next]);
    }
    state.set(node, "done");
  };
  for (const node of graph.keys()) visit(node, [node]);
});
