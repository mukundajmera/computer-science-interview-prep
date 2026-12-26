import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

async function importTypeScriptModule(relativePath) {
  const outputRoot = fs.mkdtempSync(path.join(os.tmpdir(), "portal-resource-links-test-"));

  function writeTranspiled(inputRelativePath, outputName, replacements = []) {
    const modulePath = fileURLToPath(new URL(inputRelativePath, import.meta.url));
    const source = fs.readFileSync(modulePath, "utf-8");
    const transpiled = ts.transpileModule(source, {
      compilerOptions: {
        esModuleInterop: true,
        module: ts.ModuleKind.ES2022,
        target: ts.ScriptTarget.ES2022,
      },
    });
    let outputSource = transpiled.outputText;
    for (const [pattern, replacement] of replacements) {
      outputSource = outputSource.replace(pattern, replacement);
    }
    const outputPath = path.join(outputRoot, outputName);
    fs.writeFileSync(outputPath, outputSource);
  }

  writeTranspiled("../src/lib/slug-title.ts", "slug-title.mjs");
  writeTranspiled("../src/content/resource-policy.ts", "resource-policy.mjs", [[/from ["']@\/lib\/slug-title["']/g, 'from "./slug-title.mjs"']]);
  writeTranspiled("../src/content/coding-policy.ts", "coding-policy.mjs");
  writeTranspiled("../src/content/heading-anchors.ts", "heading-anchors.mjs");
  writeTranspiled("../src/content/diagram-paths.ts", "diagram-paths.mjs", [[/from ["']@\/lib\/slug-title["']/g, 'from "./slug-title.mjs"']]);
  fs.writeFileSync(
    path.join(outputRoot, "loader.mjs"),
    `export function fileExists(relativePath) {
      return !(globalThis.__MISSING_PORTAL_FILES__?.has(relativePath) ?? false);
    }\n`
  );
  fs.writeFileSync(
    path.join(outputRoot, "source-provenance.mjs"),
    `export function isBlockedBySourceProvenance(relativePath) {
      return globalThis.__BLOCKED_SOURCE_PATHS__?.has(relativePath) ?? false;
    }
    export function isBlockedPortalRoutePath(pathname) {
      return globalThis.__BLOCKED_PORTAL_ROUTES__?.has(pathname.replace(/\\/+$/, "") || "/") ?? false;
    }\n`
  );
  const outputName = path.basename(relativePath).replace(/\.ts$/, ".mjs");
  writeTranspiled(relativePath, outputName, [
    [
      /from ["']@\/content\/coding-policy["']/g,
      'from "./coding-policy.mjs"',
    ],
    [/from ["']@\/lib\/slug-title["']/g, 'from "./slug-title.mjs"'],
    [
      /from ["']@\/content\/resource-policy["']/g,
      'from "./resource-policy.mjs"',
    ],
    [
      /from ["']@\/content\/source-provenance["']/g,
      'from "./source-provenance.mjs"',
    ],
    [
      /from ["']@\/content\/diagram-paths["']/g,
      'from "./diagram-paths.mjs"',
    ],
    [
      /from ["']@\/content\/loader["']/g,
      'from "./loader.mjs"',
    ],
    [
      /from ["']@\/content\/heading-anchors["']/g,
      'from "./heading-anchors.mjs"',
    ],
  ]);

  return import(pathToFileURL(path.join(outputRoot, outputName)).href);
}

const { repoPathToPortalRoute, rewritePortalHref, rewriteResourceHref } =
  await importTypeScriptModule("../src/content/resource-links.ts");

const source = "resources/study-plans/1-week-plan.md";
const repositoryUrl = "https://github.com/mukundajmera/computer-science-interview-prep";

test("rewriteResourceHref maps repo-relative content links to basePath-safe portal links", () => {
  assert.equal(
    rewriteResourceHref("../../01-design-patterns/behavioral/strategy/", source),
    "../../../patterns/behavioral/strategy/"
  );
  assert.equal(
    rewriteResourceHref("../../02-lld-projects/parking-lot/", source),
    "../../../lld/parking-lot/"
  );
  assert.equal(
    rewriteResourceHref("../../03-hld-concepts/cap-theorem/THEORY.md", source),
    "../../../hld-concepts/cap-theorem/"
  );
  assert.equal(
    rewriteResourceHref("../../quizzes/hld-concepts-quiz.md", source),
    "../../../quizzes/hld-concepts/"
  );
  assert.equal(
    rewriteResourceHref("../../02-lld-projects/HOW-TO-APPROACH.md", source),
    "../../../guides/how-to-approach/"
  );
  assert.equal(
    rewriteResourceHref("../../02-lld-projects/INTERVIEW-QA.md", source),
    "../../../guides/interview-qa/"
  );
  assert.equal(
    rewriteResourceHref("../../03-hld-concepts/TECHNOLOGY-SELECTION.md", source),
    "../../../guides/technology-selection/"
  );
  assert.equal(
    rewriteResourceHref("../../04-hld-projects/DESIGN-TEMPLATE.md", source),
    "../../../guides/design-template/"
  );
  assert.equal(
    rewriteResourceHref("../../06-genai-systems/GENAI-SD-FRAMEWORK.md", source),
    "../../../guides/genai-sd-framework/"
  );
  assert.equal(
    rewriteResourceHref("../../06-genai-systems/CLASSIC-VS-GENAI.md", source),
    "../../../guides/classic-vs-genai/"
  );
  assert.equal(
    rewriteResourceHref("../../06-genai-systems/PITFALLS.md", source),
    "../../../guides/pitfalls/"
  );
  assert.equal(
    rewriteResourceHref(
      "../../06-genai-systems/02-llm-hld-projects/GENAI-DESIGN-TEMPLATE.md",
      source
    ),
    "../../../genai/"
  );
  assert.equal(
    rewriteResourceHref("../../01-design-patterns/README.md", source),
    "../../../patterns/"
  );
  assert.equal(
    rewriteResourceHref("../../00-theory/README.md", source),
    "../../../theory/"
  );
  assert.equal(
    rewriteResourceHref("../../05-coding-problems/TOP-20.md", source),
    `${repositoryUrl}/blob/main/05-coding-problems/TOP-20.md`
  );
  assert.equal(rewriteResourceHref("../../README.md", source), "../../../");
  assert.equal(
    rewriteResourceHref("../../CONCEPTS.md#choosing-a-database", source),
    "../../../concepts/#choosing-a-database"
  );
  assert.equal(
    rewriteResourceHref(
      "../../CONCEPTS.md#-design-patterns-summary",
      "resources/cheatsheets/pattern-decision-tree.md"
    ),
    "../../../concepts/#design-patterns-summary"
  );
  assert.equal(
    rewriteResourceHref(
      "../../CONCEPTS.md#️-system-design-components-map",
      "resources/cheatsheets/hld-components-map.md"
    ),
    "../../../concepts/#system-design-components-map"
  );
  assert.equal(
    rewritePortalHref("/concepts", source, "/resources/study-plans/1-week-plan"),
    "../../../concepts/"
  );
  assert.equal(
    rewriteResourceHref("/02-lld-projects/parking-lot/README.md", source),
    "../../../lld/parking-lot/"
  );
});

test("rewriteResourceHref maps cross-resource links to public resource routes", () => {
  assert.equal(
    rewriteResourceHref("../templates/lld-template.md", source),
    "../../templates/lld-template/"
  );
  assert.equal(
    rewriteResourceHref("../cheatsheets/", source),
    "../../cheatsheets/"
  );
});

test("rewriteResourceHref preserves public resource non-Markdown assets as source links", () => {
  assert.equal(
    rewriteResourceHref("../templates/architecture-diagram.mmd", source),
    `${repositoryUrl}/blob/main/resources/templates/architecture-diagram.mmd`
  );
  assert.equal(
    rewriteResourceHref("../templates/export.csv", source),
    `${repositoryUrl}/blob/main/resources/templates/export.csv`
  );
  assert.equal(
    rewriteResourceHref("/resources/templates/export.csv", source),
    `${repositoryUrl}/blob/main/resources/templates/export.csv`
  );
  assert.equal(
    rewriteResourceHref("/resources/templates/architecture-diagram.mmd", source),
    `${repositoryUrl}/blob/main/resources/templates/architecture-diagram.mmd`
  );
});

test("rewriteResourceHref rejects non-public source-intake links", () => {
  assert.throws(
    () => rewriteResourceHref("../source-intake/temp-upload/README.md", source),
    /Forbidden portal content link/
  );
  assert.throws(
    () => rewriteResourceHref("/resources/source-intake/temp-upload/", source),
    /Forbidden portal content link/
  );
  assert.throws(
    () => rewriteResourceHref("../practice-labs/lab-one.md", source),
    /Forbidden portal content link/
  );
  assert.throws(
    () => rewriteResourceHref("/resources/practice-labs/lab-one/", source),
    /Forbidden portal content link/
  );
  assert.throws(
    () =>
      rewritePortalHref(
        "../../temp_upload/INTEGRATION-PLAN.md",
        source,
        "/resources/study-plans/1-week-plan"
      ),
    /Forbidden portal content link/
  );
});

test("rewritePortalHref turns blocked derivative-review links inert", () => {
  globalThis.__BLOCKED_SOURCE_PATHS__ = new Set([
    "00-theory/system-design-fundamentals/cap-theorem.md",
  ]);
  globalThis.__BLOCKED_PORTAL_ROUTES__ = new Set([
    "/theory/system-design-fundamentals/cap-theorem",
  ]);

  assert.equal(
    rewritePortalHref(
      "../../00-theory/system-design-fundamentals/cap-theorem.md",
      "03-hld-concepts/cap-theorem/THEORY.md",
      "/hld-concepts/cap-theorem"
    ),
    "#"
  );
  assert.equal(
    rewritePortalHref(
      "/theory/system-design-fundamentals/cap-theorem",
      "03-hld-concepts/cap-theorem/THEORY.md",
      "/hld-concepts/cap-theorem"
    ),
    "#"
  );

  delete globalThis.__BLOCKED_SOURCE_PATHS__;
  delete globalThis.__BLOCKED_PORTAL_ROUTES__;
});

test("rewriteResourceHref preserves external and same-document links", () => {
  assert.equal(
    rewriteResourceHref("https://example.com/a.md", source),
    "https://example.com/a.md"
  );
  assert.equal(rewriteResourceHref("#daily-checklist", source), "#daily-checklist");
  assert.equal(
    rewriteResourceHref("#3-evaluation-metrics--benchmarks", source),
    "#3-evaluation-metrics-benchmarks"
  );
  assert.equal(
    rewriteResourceHref("#21-continuous-batching-scheduler", source),
    "#2-1-continuous-batching-scheduler"
  );
  assert.equal(
    rewritePortalHref(
      "../../06-genai-systems/02-llm-hld-projects/inference-serving-platform/DESIGN.md#21-continuous-batching-scheduler",
      source,
      "/resources/study-plans/1-week-plan"
    ),
    "../../../genai/hld/inference-serving-platform/#2-1-continuous-batching-scheduler"
  );
});

test("rewriteResourceHref maps absolute portal links without domain-root paths", () => {
  assert.equal(rewriteResourceHref("/patterns", source), "../../../patterns/");
  assert.equal(
    rewriteResourceHref("/resources/study-plans/1-week-plan#daily-checklist", source),
    "./#daily-checklist"
  );
  assert.equal(
    rewritePortalHref("/theory", "README.md", "/"),
    "theory/"
  );
});

test("rewriteResourceHref maps solution files through interview problem metadata", () => {
  assert.equal(
    rewriteResourceHref("../../solutions/lld-parking-lot.md", source, {
      solutionEntries: [
        {
          type: "lld",
          slug: "parking-lot",
          solutionPath: "solutions/lld-parking-lot.md",
        },
      ],
    }),
    "../../../interview/lld/parking-lot/"
  );
});

test("rewritePortalHref preserves GitHub-only practice assets as source links", () => {
  const codingSource = "05-coding-problems/bfs-dfs/README.md";
  const codingRoute = "/coding/bfs-dfs";

  assert.equal(
    rewritePortalHref(
      "../../solutions/coding-bfs-dfs.md",
      codingSource,
      codingRoute
    ),
    `${repositoryUrl}/blob/main/solutions/coding-bfs-dfs.md`
  );
  assert.equal(
    rewritePortalHref(
      "../../flashcards/bfs-dfs.md",
      codingSource,
      codingRoute
    ),
    "../../flashcards/bfs-dfs/"
  );
  assert.equal(
    rewritePortalHref(
      "../../quizzes/bfs-dfs-quiz.md",
      codingSource,
      codingRoute
    ),
    "../../quizzes/bfs-dfs/"
  );
});

test("coding reference docs do not loop to /coding and coach answers resolve in portal", () => {
  const source = "05-coding-problems/sliding-window/README.md";
  const route = "/coding/sliding-window";
  assert.equal(
    rewritePortalHref("../PATTERN-SD-MAP.md", source, route),
    `${repositoryUrl}/blob/main/05-coding-problems/PATTERN-SD-MAP.md`
  );
  assert.equal(
    rewritePortalHref("../TOP-20.md", source, route),
    `${repositoryUrl}/blob/main/05-coding-problems/TOP-20.md`
  );
  assert.equal(
    rewritePortalHref("../../solutions/coding-sliding-window.md", source, route, {
      solutionEntries: [
        {
          type: "coding",
          slug: "sliding-window-pack",
          solutionPath: "solutions/coding-sliding-window.md",
        },
      ],
    }),
    "../../interview/coding/sliding-window-pack/"
  );
});

test("rewritePortalHref maps flashcards, quiz answers, and new portal route roots", () => {
  const sourceDoc = "05-coding-problems/bfs-dfs/README.md";
  const sourceRoute = "/coding/bfs-dfs";

  assert.equal(
    rewritePortalHref("../../flashcards/README.md", sourceDoc, sourceRoute),
    "../../flashcards/"
  );
  assert.equal(
    rewritePortalHref("../../flashcards/AGENTS.md", sourceDoc, sourceRoute),
    `${repositoryUrl}/blob/main/flashcards/AGENTS.md`
  );
  assert.equal(
    rewritePortalHref(
      "../../quizzes/answers/bfs-dfs-answers.md",
      sourceDoc,
      sourceRoute
    ),
    "../../reveal/quiz-answer/bfs-dfs/"
  );

  assert.equal(rewritePortalHref("/flashcards", sourceDoc, sourceRoute), "../../flashcards/");
  assert.equal(rewritePortalHref("/learning-paths", sourceDoc, sourceRoute), "../../learning-paths/");
  assert.equal(
    rewritePortalHref("/reveal/quiz-answer/bfs-dfs", sourceDoc, sourceRoute),
    "../../reveal/quiz-answer/bfs-dfs/"
  );
  assert.equal(rewritePortalHref("/start", sourceDoc, sourceRoute), "../../start/");

  globalThis.__MISSING_PORTAL_FILES__ = new Set([
    "flashcards/missing-deck.md",
    "quizzes/answers/no-answer-answers.md",
    "quizzes/no-quiz-quiz.md",
  ]);
  try {
    assert.equal(
      rewritePortalHref("../../flashcards/missing-deck.md", sourceDoc, sourceRoute),
      `${repositoryUrl}/blob/main/flashcards/missing-deck.md`
    );
    assert.equal(
      rewritePortalHref(
        "../../quizzes/answers/no-answer-answers.md",
        sourceDoc,
        sourceRoute
      ),
      `${repositoryUrl}/blob/main/quizzes/answers/no-answer-answers.md`
    );
    assert.equal(
      rewritePortalHref(
        "../../quizzes/answers/no-quiz-answers.md",
        sourceDoc,
        sourceRoute
      ),
      `${repositoryUrl}/blob/main/quizzes/answers/no-quiz-answers.md`
    );
  } finally {
    delete globalThis.__MISSING_PORTAL_FILES__;
  }
});

test("rewritePortalHref maps problem-bank docs to practice routes while preserving collections as source links", () => {
  const codingSource = "05-coding-problems/README.md";
  const codingRoute = "/coding";

  assert.equal(
    rewritePortalHref("./problem-bank/README.md", codingSource, codingRoute),
    "practice/"
  );
  assert.equal(
    rewritePortalHref(
      "./problem-bank/IMPLEMENTATION-PLAN.md",
      codingSource,
      codingRoute
    ),
    "practice/overview/implementation-plan/"
  );
  assert.equal(
    rewritePortalHref(
      "./problem-bank/lc-0001-two-sum/README.md",
      codingSource,
      codingRoute
    ),
    "practice/array/lc-0001-two-sum/"
  );
  assert.equal(
    rewritePortalHref(
      "./problem-bank/lc-0001-two-sum/solutions.json",
      codingSource,
      codingRoute
    ),
    `${repositoryUrl}/blob/main/05-coding-problems/problem-bank/lc-0001-two-sum/solutions.json`
  );
  assert.equal(
    rewritePortalHref("./collections/README.md", codingSource, codingRoute),
    `${repositoryUrl}/blob/main/05-coding-problems/collections/README.md`
  );
  assert.equal(
    rewritePortalHref("./collections/", codingSource, codingRoute),
    `${repositoryUrl}/tree/main/05-coding-problems/collections`
  );
});

test("rewritePortalHref keeps missing quiz markdown as source links", () => {
  const codingSource = "05-coding-problems/trie/README.md";
  const codingRoute = "/coding/trie";
  globalThis.__MISSING_PORTAL_FILES__ = new Set(["quizzes/trie-quiz.md"]);

  assert.equal(
    rewritePortalHref("../../quizzes/trie-quiz.md", codingSource, codingRoute),
    `${repositoryUrl}/blob/main/quizzes/trie-quiz.md`
  );

  delete globalThis.__MISSING_PORTAL_FILES__;
});

test("rewritePortalHref preserves pattern implementation links as source tree URLs", () => {
  const patternSource = "01-design-patterns/creational/builder/THEORY.md";
  const patternRoute = "/patterns/creational/builder";

  assert.equal(
    rewritePortalHref("./java/v1-basic/", patternSource, patternRoute),
    `${repositoryUrl}/tree/main/01-design-patterns/creational/builder/java/v1-basic`
  );
  assert.equal(
    rewritePortalHref("./python/v1-basic/", patternSource, patternRoute),
    `${repositoryUrl}/tree/main/01-design-patterns/creational/builder/python/v1-basic`
  );
  assert.equal(
    rewritePortalHref("./README.md", patternSource, patternRoute),
    "./"
  );
});

test("rewritePortalHref preserves GenAI diagram artifacts as source blob URLs", () => {
  const genaiSource =
    "06-genai-systems/02-llm-hld-projects/semantic-retrieval-platform/DESIGN.md";
  const genaiRoute = "/genai/hld/semantic-retrieval-platform";

  assert.equal(
    rewritePortalHref("./diagrams/architecture.mmd", genaiSource, genaiRoute),
    `${repositoryUrl}/blob/main/06-genai-systems/02-llm-hld-projects/semantic-retrieval-platform/diagrams/architecture.mmd`
  );
  assert.equal(
    rewritePortalHref("./APPROACH.md", genaiSource, genaiRoute),
    "./"
  );
});

test("rewritePortalHref turns a link to a shown diagram into an in-page anchor, and only then", () => {
  const doc = "06-genai-systems/00-concepts/agents-mcp-memory/README.md";
  const route = "/genai/concepts/agents-mcp-memory";
  const shared = "06-genai-systems/diagrams/agent_loop.mmd";
  const shown = new Set([shared]);
  assert.equal(
    rewritePortalHref("../../diagrams/agent_loop.mmd", doc, route, { diagramPaths: shown }),
    "#diagram-06-genai-systems-diagrams-agent-loop"
  );
  // a fragment on the link is dropped: the anchor is the diagram
  assert.equal(
    rewritePortalHref("../../diagrams/agent_loop.mmd#x", doc, route, { diagramPaths: shown }),
    "#diagram-06-genai-systems-diagrams-agent-loop"
  );
  // not in the shown set: old behaviour, a link to the source (never the /genai index)
  assert.equal(
    rewritePortalHref("../../diagrams/agent_loop.mmd", doc, route, { diagramPaths: new Set() }),
    `${repositoryUrl}/blob/main/06-genai-systems/diagrams/agent_loop.mmd`
  );
  assert.equal(
    rewritePortalHref("../../diagrams/agent_loop.mmd", doc, route),
    `${repositoryUrl}/blob/main/06-genai-systems/diagrams/agent_loop.mmd`
  );
  // other links on the same page are untouched by the set
  assert.equal(
    rewritePortalHref("../../01-llm-lld-projects/", doc, route, { diagramPaths: shown }),
    "../../"
  );
  // a blocked source path stays blocked even if it is in the set
  globalThis.__BLOCKED_SOURCE_PATHS__ = new Set([shared]);
  try {
    assert.equal(rewritePortalHref("../../diagrams/agent_loop.mmd", doc, route, { diagramPaths: shown }), "#");
  } finally {
    delete globalThis.__BLOCKED_SOURCE_PATHS__;
  }
});

test("repoPathToPortalRoute returns a route for every document rendered by a page loader", () => {
  const solutionEntries = [
    {
      type: "lld",
      slug: "parking-lot",
      solutionPath: "solutions/lld-parking-lot.md",
    },
  ];
  const renderedDocs = [
    // Root docs
    "README.md",
    "CONCEPTS.md",
    "QUICK-START.md",
    // 00-theory
    "00-theory/README.md",
    "00-theory/system-design-fundamentals/README.md",
    "00-theory/system-design-fundamentals/cap-theorem.md",
    // 01-design-patterns
    "01-design-patterns/README.md",
    "01-design-patterns/creational/README.md",
    "01-design-patterns/creational/builder/README.md",
    "01-design-patterns/creational/builder/THEORY.md",
    // 02-lld-projects
    "02-lld-projects/README.md",
    "02-lld-projects/parking-lot/PROBLEM.md",
    "02-lld-projects/parking-lot/DESIGN.md",
    "02-lld-projects/parking-lot/APPROACH.md",
    "02-lld-projects/parking-lot/CODE-WALKTHROUGH.md",
    "02-lld-projects/parking-lot/RUBRIC.md",
    "02-lld-projects/parking-lot/PITFALLS.md",
    "02-lld-projects/parking-lot/FOLLOW-UPS.md",
    "02-lld-projects/parking-lot/STRONG-ANSWER.md",
    // 03-hld-concepts
    "03-hld-concepts/README.md",
    "03-hld-concepts/cap-theorem/THEORY.md",
    "03-hld-concepts/cap-theorem/INTERVIEW-QA.md",
    // 04-hld-projects
    "04-hld-projects/README.md",
    "04-hld-projects/url-shortener/PROBLEM.md",
    "04-hld-projects/url-shortener/DESIGN.md",
    "04-hld-projects/url-shortener/APPROACH.md",
    "04-hld-projects/url-shortener/RUBRIC.md",
    "04-hld-projects/url-shortener/PITFALLS.md",
    "04-hld-projects/url-shortener/FOLLOW-UPS.md",
    "04-hld-projects/url-shortener/COMPARISON.md",
    "04-hld-projects/url-shortener/STRONG-ANSWER.md",
    // 05-coding-problems
    "05-coding-problems/README.md",
    "05-coding-problems/bfs-dfs/README.md",
    "05-coding-problems/bfs-dfs/PROBLEMS.md",
    // 06-genai-systems/00-concepts
    "06-genai-systems/00-concepts/rag-fundamentals/README.md",
    "06-genai-systems/00-concepts/rag-fundamentals/ADVANCED-RAG.md",
    "06-genai-systems/00-concepts/rag-fundamentals/RAG-EVALUATION.md",
    "06-genai-systems/00-concepts/rag-fundamentals/INTERVIEW-QA.md",
    // 06-genai-systems/01-llm-lld-projects
    "06-genai-systems/01-llm-lld-projects/prompt-registry/PROBLEM.md",
    "06-genai-systems/01-llm-lld-projects/prompt-registry/DESIGN.md",
    "06-genai-systems/01-llm-lld-projects/prompt-registry/APPROACH.md",
    "06-genai-systems/01-llm-lld-projects/prompt-registry/CODE-WALKTHROUGH.md",
    "06-genai-systems/01-llm-lld-projects/prompt-registry/RUBRIC.md",
    "06-genai-systems/01-llm-lld-projects/prompt-registry/PITFALLS.md",
    "06-genai-systems/01-llm-lld-projects/prompt-registry/FOLLOW-UPS.md",
    // 06-genai-systems/02-llm-hld-projects
    "06-genai-systems/02-llm-hld-projects/semantic-retrieval-platform/PROBLEM.md",
    "06-genai-systems/02-llm-hld-projects/semantic-retrieval-platform/DESIGN.md",
    "06-genai-systems/02-llm-hld-projects/semantic-retrieval-platform/APPROACH.md",
    "06-genai-systems/02-llm-hld-projects/semantic-retrieval-platform/RUBRIC.md",
    "06-genai-systems/02-llm-hld-projects/semantic-retrieval-platform/PITFALLS.md",
    "06-genai-systems/02-llm-hld-projects/semantic-retrieval-platform/FOLLOW-UPS.md",
    "06-genai-systems/02-llm-hld-projects/semantic-retrieval-platform/COMPARISON.md",
    "06-genai-systems/02-llm-hld-projects/semantic-retrieval-platform/STRONG-ANSWER.md",
    "06-genai-systems/02-llm-hld-projects/semantic-retrieval-platform/INTERVIEW-GUIDE.md",
    "06-genai-systems/02-llm-hld-projects/semantic-retrieval-platform/INTERVIEW-QA.md",
    // case-studies
    "case-studies/README.md",
    "case-studies/netflix-streaming.md",
    // quizzes & answers
    "quizzes/hld-concepts-quiz.md",
    "quizzes/answers/hld-concepts-answers.md",
    // flashcards
    "flashcards/README.md",
    "flashcards/bfs-dfs.md",
    // resources
    "resources/README.md",
    "resources/study-plans/README.md",
    "resources/study-plans/1-week-plan.md",
    // solutions
    "solutions/lld-parking-lot.md",
  ];

  for (const docPath of renderedDocs) {
    const route = repoPathToPortalRoute(docPath, solutionEntries);
    assert.notEqual(route, null, `Expected portal route for ${docPath}`);
  }
});
