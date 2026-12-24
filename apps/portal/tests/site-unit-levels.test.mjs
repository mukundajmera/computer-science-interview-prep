import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const repoRoot = path.resolve(portalRoot, "..", "..");

async function importUnitLevels() {
  const outDir = fs.mkdtempSync(path.join(os.tmpdir(), "portal-unit-levels-"));
  const source = fs.readFileSync(path.join(portalRoot, "src/content/unit-levels.ts"), "utf-8");
  const out = ts.transpileModule(source, {
    compilerOptions: {
      esModuleInterop: true,
      module: ts.ModuleKind.ES2022,
      target: ts.ScriptTarget.ES2022,
    },
  });
  fs.writeFileSync(path.join(outDir, "unit-levels.mjs"), out.outputText);
  return import(pathToFileURL(path.join(outDir, "unit-levels.mjs")).href);
}

const levels = await importUnitLevels();
const VALID = new Set(["beginner", "intermediate", "advanced"]);

function projectFolders(root, requireProblem) {
  return fs
    .readdirSync(path.join(repoRoot, root), { withFileTypes: true })
    .filter((entry) => entry.isDirectory() && !entry.name.startsWith("."))
    .map((entry) => entry.name)
    .filter(
      (name) => !requireProblem || fs.existsSync(path.join(repoRoot, root, name, "PROBLEM.md"))
    )
    .sort();
}

// 04-hld-projects/tools holds helper scripts, not a lesson.
const LLD = projectFolders("02-lld-projects", true);
const HLD = projectFolders("04-hld-projects", false).filter((name) => name !== "tools");

test("every LLD and HLD project page has an explicit level, and no key is stale", () => {
  assert.deepEqual(Object.keys(levels.LLD_PROJECT_LEVELS).sort(), LLD);
  assert.deepEqual(Object.keys(levels.HLD_PROJECT_LEVELS).sort(), HLD);
  for (const map of [levels.LLD_PROJECT_LEVELS, levels.HLD_PROJECT_LEVELS]) {
    for (const [folder, level] of Object.entries(map)) {
      assert.ok(VALID.has(level), `${folder}: ${level}`);
    }
  }
});

function theoryKeys() {
  const root = path.join(repoRoot, "00-theory");
  const keys = [];
  for (const area of fs.readdirSync(root, { withFileTypes: true })) {
    if (!area.isDirectory() || area.name.startsWith(".")) continue;
    for (const file of fs.readdirSync(path.join(root, area.name))) {
      if (file.endsWith(".md") && !file.startsWith(".")) {
        keys.push(`${area.name}/${file.slice(0, -3)}`);
      }
    }
  }
  return keys.sort();
}

function patternKeys() {
  const keys = [];
  for (const category of ["creational", "structural", "behavioral"]) {
    for (const name of projectFolders(`01-design-patterns/${category}`, false)) {
      keys.push(`${category}/${name}`);
    }
  }
  return keys.sort();
}

test("every theory article, design pattern and HLD concept has an explicit level, and no key is stale", () => {
  assert.deepEqual(Object.keys(levels.THEORY_LEVELS).sort(), theoryKeys());
  assert.deepEqual(Object.keys(levels.PATTERN_LEVELS).sort(), patternKeys());
  assert.deepEqual(
    Object.keys(levels.HLD_CONCEPT_LEVELS).sort(),
    projectFolders("03-hld-concepts", false)
  );
  for (const map of [levels.THEORY_LEVELS, levels.PATTERN_LEVELS, levels.HLD_CONCEPT_LEVELS]) {
    for (const [key, level] of Object.entries(map)) {
      assert.ok(VALID.has(level), `${key}: ${level}`);
    }
  }
});

function genaiDirs(sub) {
  return projectFolders(`06-genai-systems/${sub}`, false);
}

test("GenAI, coding and case-study pages have an explicit level, and no key is stale", () => {
  assert.deepEqual(Object.keys(levels.GENAI_CONCEPT_LEVELS).sort(), genaiDirs("00-concepts"));
  assert.deepEqual(Object.keys(levels.GENAI_LLD_LEVELS).sort(), genaiDirs("01-llm-lld-projects"));
  assert.deepEqual(Object.keys(levels.GENAI_HLD_LEVELS).sort(), genaiDirs("02-llm-hld-projects"));
  assert.deepEqual(
    Object.keys(levels.CODING_TOPIC_LEVELS).sort(),
    projectFolders("05-coding-problems", false).filter(
      (name) => name !== "problem-bank" && name !== "collections"
    )
  );
  assert.deepEqual(Object.keys(levels.CASE_STUDY_LEVELS).sort(),
    projectFolders("case-studies", false).filter((name) => name !== "diagrams")
  );
  for (const map of [
    levels.GENAI_CONCEPT_LEVELS,
    levels.GENAI_LLD_LEVELS,
    levels.GENAI_HLD_LEVELS,
    levels.CODING_TOPIC_LEVELS,
    levels.CASE_STUDY_LEVELS,
  ]) {
    for (const [key, level] of Object.entries(map)) {
      assert.ok(VALID.has(level), `${key}: ${level}`);
    }
  }
});

test("the snapshot pins every level in every table", () => {
  const snapshot = JSON.parse(
    fs.readFileSync(path.join(portalRoot, "tests/fixtures/unit-levels.snapshot.json"), "utf-8")
  );
  assert.deepEqual(Object.keys(snapshot).sort(), [
    "caseStudies",
    "coding",
    "genaiConcepts",
    "genaiHld",
    "genaiLld",
    "hld",
    "hldConcepts",
    "lld",
    "patterns",
    "theory",
  ]);
  const total = Object.values(snapshot).reduce((n, table) => n + Object.keys(table).length, 0);
  assert.equal(total, 61 + 53 + 77 + 23 + 64 + 20 + 17 + 16 + 27 + 18);
  assert.deepEqual(levels.LLD_PROJECT_LEVELS, snapshot.lld);
  assert.deepEqual(levels.HLD_PROJECT_LEVELS, snapshot.hld);
  assert.deepEqual(levels.THEORY_LEVELS, snapshot.theory);
  assert.deepEqual(levels.PATTERN_LEVELS, snapshot.patterns);
  assert.deepEqual(levels.HLD_CONCEPT_LEVELS, snapshot.hldConcepts);
  assert.deepEqual(levels.GENAI_CONCEPT_LEVELS, snapshot.genaiConcepts);
  assert.deepEqual(levels.GENAI_LLD_LEVELS, snapshot.genaiLld);
  assert.deepEqual(levels.GENAI_HLD_LEVELS, snapshot.genaiHld);
  assert.deepEqual(levels.CODING_TOPIC_LEVELS, snapshot.coding);
  assert.deepEqual(levels.CASE_STUDY_LEVELS, snapshot.caseStudies);
});

test("lesson levels come from the unit tables", () => {
  assert.equal(levels.lessonLevel("theory", "big-data-structures/merkle-tree"), "advanced");
  assert.equal(levels.lessonLevel("theory", "complexity-analysis/big-o-notation"), "intermediate");
  assert.equal(levels.lessonLevel("pattern", "creational/abstract-factory"), "advanced");
  assert.equal(levels.lessonLevel("pattern", "creational/singleton"), "intermediate");
  assert.equal(levels.lessonLevel("hld-concept", "cdn"), "advanced");
  assert.equal(levels.lessonLevel("hld-concept", "caching"), "intermediate");
  assert.equal(levels.lessonLevel("theory", "no/such-article"), "intermediate");
  assert.equal(levels.lessonLevel("pattern", "no/such"), "intermediate");
  assert.equal(levels.lessonLevel("hld-concept", "no-such"), "intermediate");
  const theory = new Set(Object.values(levels.THEORY_LEVELS));
  assert.equal(theory.size, 3, "theory should use all three levels");
});

test("GenAI concepts are no longer all advanced, and coding topics are no longer all intermediate", () => {
  assert.equal(levels.lessonLevel("genai-concept", "ml-generalization"), "intermediate");
  assert.equal(levels.lessonLevel("genai-concept", "model-routing-orchestration"), "intermediate");
  assert.equal(levels.lessonLevel("genai-concept", "prompting-tools-agents"), "intermediate");
  assert.equal(levels.lessonLevel("genai-concept", "agents-mcp-memory"), "advanced");
  assert.equal(levels.lessonLevel("genai-concept", "attention-variants-gqa-mqa"), "intermediate");
  const lldKey = Object.keys(levels.GENAI_LLD_LEVELS)[0];
  assert.equal(levels.lessonLevel("genai-lld", lldKey), levels.GENAI_LLD_LEVELS[lldKey]);
  for (const [section, table] of [
    ["genai-lld", levels.GENAI_LLD_LEVELS],
    ["genai-hld", levels.GENAI_HLD_LEVELS],
    ["genai-concept", levels.GENAI_CONCEPT_LEVELS],
    ["coding", levels.CODING_TOPIC_LEVELS],
    ["case-study", levels.CASE_STUDY_LEVELS],
  ]) {
    for (const [key, level] of Object.entries(table)) {
      assert.equal(levels.lessonLevel(section, key), level, `${section}/${key}`);
    }
  }
  assert.equal(levels.lessonLevel("coding", "no-such-topic"), "intermediate");
  assert.equal(levels.lessonLevel("case-study", "no-such-study"), "intermediate");
  assert.ok(new Set(Object.values(levels.CODING_TOPIC_LEVELS)).size >= 2);
  assert.ok(new Set(Object.values(levels.GENAI_CONCEPT_LEVELS)).size >= 2);
});

test("levels come from the audit proposals, not from the section", () => {
  assert.equal(levels.projectLevel("lld", "lru-cache"), "advanced");
  assert.equal(levels.projectLevel("lld", "parking-lot"), "intermediate");
  assert.equal(levels.projectLevel("lld", "chess-game"), "intermediate");
  assert.equal(levels.projectLevel("lld", "tic-tac-toe"), "intermediate");
  assert.equal(levels.projectLevel("lld", "connect-four"), "beginner");
  assert.equal(levels.projectLevel("lld", "rideshare-matching-engine"), "advanced");
  assert.equal(levels.projectLevel("hld", "ride-sharing"), "advanced");
  assert.equal(levels.projectLevel("hld", "metrics-monitoring"), "advanced");
  assert.equal(levels.projectLevel("hld", "url-shortener"), "intermediate");
  assert.equal(levels.projectLevel("hld", "search-autocomplete"), "intermediate");
  const lld = new Set(Object.values(levels.LLD_PROJECT_LEVELS));
  const hld = new Set(Object.values(levels.HLD_PROJECT_LEVELS));
  assert.ok(lld.size === 3, "LLD should use all three levels");
  assert.ok(hld.size >= 2, "HLD should use more than one level");
});

test("the same folder name gets its own level in LLD and HLD", () => {
  assert.equal(levels.projectLevel("lld", "chess-game"), "intermediate");
  assert.equal(levels.projectLevel("lld", "rate-limiter"), "advanced");
  assert.equal(levels.projectLevel("lld", "notification-service"), "advanced");
  assert.equal(levels.projectLevel("hld", "notification-service"), "advanced");
  assert.equal(levels.projectLevel("lld", "tic-tac-toe"), "intermediate");
  assert.equal(levels.projectLevel("hld", "pastebin"), "intermediate");
});

test("unlisted folders fall back to intermediate", () => {
  assert.equal(levels.projectLevel("lld", "not-a-project"), "intermediate");
  assert.equal(levels.projectLevel("hld", "tools"), "intermediate");
});

test("the registry takes project levels from the unit table", () => {
  const registry = fs.readFileSync(path.join(portalRoot, "src/content/registry.ts"), "utf-8");
  assert.doesNotMatch(registry, /const DIFFICULTY/);
  assert.doesNotMatch(registry, /getDifficulty/);
  assert.match(registry, /difficulty: lessonLevel\("theory", `\$\{area\}\/\$\{slug\}`\)/);
  assert.match(registry, /difficulty: lessonLevel\("pattern", `\$\{cat\}\/\$\{pat\}`\)/);
  assert.match(registry, /difficulty: lessonLevel\("hld-concept", concept\)/);
  assert.match(registry, /difficulty: lessonLevel\("genai-concept", concept\)/);
  assert.match(registry, /difficulty: lessonLevel\("genai-lld", proj\)/);
  assert.match(registry, /difficulty: lessonLevel\("genai-hld", proj\)/);
  assert.match(registry, /difficulty: lessonLevel\("coding", topic\)/);
  assert.match(registry, /difficulty: lessonLevel\("case-study", study\)/);
  assert.match(registry, /difficulty: projectLevel\("lld", proj\)/);
  assert.match(registry, /difficulty: projectLevel\("hld", proj\)/);
});

const RETIRED_GENAI_HLD = new Set(["llm-evaluation-safety-platform", "llm-safety-eval-platform"]);

test("exported project pages show the level from the unit table", (t) => {
  const outDir = path.join(portalRoot, "out");
  if (!fs.existsSync(outDir)) {
    t.diagnostic("apps/portal/out not built, so the exported badge check did not run.");
    return;
  }
  const wrong = [];
  for (const [section, map] of [
    ["lld", levels.LLD_PROJECT_LEVELS],
    ["hld", levels.HLD_PROJECT_LEVELS],
    ["theory", levels.THEORY_LEVELS],
    ["patterns", levels.PATTERN_LEVELS],
    ["hld-concepts", levels.HLD_CONCEPT_LEVELS],
    ["genai/concepts", levels.GENAI_CONCEPT_LEVELS],
    ["genai/lld", levels.GENAI_LLD_LEVELS],
    ["genai/hld", levels.GENAI_HLD_LEVELS],
    ["coding", levels.CODING_TOPIC_LEVELS],
    ["case-studies", levels.CASE_STUDY_LEVELS],
  ]) {
    for (const [folder, level] of Object.entries(map)) {
      // Retired projects answer with a pointer page that carries no level badge.
      if (section === "genai/hld" && RETIRED_GENAI_HLD.has(folder)) continue;
      const file = path.join(outDir, section, folder, "index.html");
      if (!fs.existsSync(file)) {
        wrong.push(`${section}/${folder}: no page`);
        continue;
      }
      const html = fs.readFileSync(file, "utf-8");
      const badge = html.match(/<h1[^>]*>[^<]*<\/h1><span[^>]*>([^<]*)<\/span>/);
      if (!badge || badge[1].trim().toLowerCase() !== level) {
        wrong.push(`${section}/${folder}: ${badge ? badge[1] : "no badge"} vs ${level}`);
      }
    }
  }
  assert.deepEqual(wrong, []);
});
import "./require-export.mjs";
