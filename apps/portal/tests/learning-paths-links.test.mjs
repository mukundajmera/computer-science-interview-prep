import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

const portalRoot = fileURLToPath(new URL("..", import.meta.url));

// Transpile the real content modules into a temp dir inside apps/portal so
// npm imports (gray-matter, ...) resolve and the registry scans the real
// repo tree (safe-content resolves REPO_ROOT from the working directory).
const MODULES = {
  "sections.mjs": "src/lib/sections.ts",
  "utils.mjs": "src/lib/utils.ts",
  "slug-title.mjs": "src/lib/slug-title.ts",
  "coding-policy.mjs": "src/content/coding-policy.ts",
  "safe-content.mjs": "src/content/safe-content.ts",
  "source-provenance.mjs": "src/content/source-provenance.ts",
  "resource-policy.mjs": "src/content/resource-policy.ts",
  "learning-metadata.mjs": "src/content/learning-metadata.ts",
  "draft-detection.mjs": "src/content/draft-detection.ts",
  "unit-levels.mjs": "src/content/unit-levels.ts",
  "unit-order.mjs": "src/content/unit-order.ts",
  "prereq-order.mjs": "src/content/prereq-order.ts",
  "loader.mjs": "src/content/loader.ts",
  "registry.mjs": "src/content/registry.ts",
  "route-manifest.mjs": "src/content/route-manifest.ts",
  "learning-path-data.mjs": "src/components/learning-paths/LearningPathData.ts",
};

const SPECIFIER_MAP = [
  [/@\/lib\/sections/g, "./sections.mjs"],
  [/@\/lib\/utils/g, "./utils.mjs"],
  [/@\/lib\/slug-title/g, "./slug-title.mjs"],
  [/@\/content\/coding-policy/g, "./coding-policy.mjs"],
  [/@\/content\/safe-content/g, "./safe-content.mjs"],
  [/@\/content\/source-provenance/g, "./source-provenance.mjs"],
  [/@\/content\/resource-policy/g, "./resource-policy.mjs"],
  [/@\/content\/registry/g, "./registry.mjs"],
  ["from \"./loader\"", 'from "./loader.mjs"'],
  ["from \"./safe-content\"", 'from "./safe-content.mjs"'],
  ["from \"./coding-policy\"", 'from "./coding-policy.mjs"'],
  ["from \"./source-provenance\"", 'from "./source-provenance.mjs"'],
  ["from \"./learning-metadata\"", 'from "./learning-metadata.mjs"'],
  ["from \"./draft-detection\"", 'from "./draft-detection.mjs"'],
  ["from \"./unit-levels\"", 'from "./unit-levels.mjs"'],
  ["from \"./unit-order\"", 'from "./unit-order.mjs"'],
  ["from \"./prereq-order\"", 'from "./prereq-order.mjs"'],
];

function buildModules() {
  const dir = fs.mkdtempSync(path.join(portalRoot, ".learning-paths-test-"));
  for (const [outName, rel] of Object.entries(MODULES)) {
    const source = fs.readFileSync(path.join(portalRoot, rel), "utf-8");
    let output = ts.transpileModule(source, {
      compilerOptions: {
        esModuleInterop: true,
        module: ts.ModuleKind.ES2022,
        target: ts.ScriptTarget.ES2022,
      },
    }).outputText;
    for (const [pattern, replacement] of SPECIFIER_MAP) {
      output = output.replace(pattern, replacement);
    }
    fs.writeFileSync(path.join(dir, outName), output);
  }
  return dir;
}

let tmpDir;
let manifestHrefs;
let learningPaths;

test.before(async () => {
  // safe-content resolves REPO_ROOT from env first; make it explicit so the
  // test scans the real repo no matter where node was invoked from
  process.env.REPO_ROOT = path.resolve(portalRoot, "..", "..");
  tmpDir = buildModules();
  const registry = await import(pathToFileURL(path.join(tmpDir, "registry.mjs")).href);
  const routeManifest = await import(pathToFileURL(path.join(tmpDir, "route-manifest.mjs")).href);
  const sections = await import(pathToFileURL(path.join(tmpDir, "sections.mjs")).href);
  const data = await import(pathToFileURL(path.join(tmpDir, "learning-path-data.mjs")).href);

  const manifest = routeManifest.createRouteManifest({
    registry: registry.buildRegistry(),
    quizSlugs: [],
    interviewProblems: [],
    sections: sections.PORTAL_SECTIONS,
  });
  manifestHrefs = new Set(manifest.routes.map((route) => route.href));
  learningPaths = data.LEARNING_PATHS_DATA;
});

test.after(() => {
  if (tmpDir) fs.rmSync(tmpDir, { recursive: true, force: true });
});

function allStepLinks() {
  return learningPaths.flatMap((pathItem) =>
    pathItem.milestones.flatMap((milestone) =>
      milestone.items.map((item) => ({ path: pathItem.title, ...item }))
    )
  );
}

test("every learning-path link resolves to a real route in the manifest", () => {
  const links = allStepLinks();
  assert.ok(links.length > 0, "no learning-path steps found");
  const broken = links.filter((step) => !manifestHrefs.has(step.href));
  assert.deepEqual(
    broken.map((step) => `${step.title} -> ${step.href}`),
    []
  );
});

test("no learning-path link is a bare section root", () => {
  const sectionRoots = new Set([
    "/theory",
    "/patterns",
    "/coding",
    "/lld",
    "/hld-concepts",
    "/hld",
    "/genai",
    "/case-studies",
    "/quizzes",
    "/flashcards",
    "/interview",
    "/resources",
    "/learning-paths",
  ]);
  const offenders = allStepLinks().filter((step) => sectionRoots.has(step.href));
  assert.deepEqual(
    offenders.map((step) => `${step.title} -> ${step.href}`),
    []
  );
});
