import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test from "node:test";
import { createRequire } from "node:module";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

// Renders the real ProgressDashboard to markup (react-dom/server) with a stubbed useProgress, so the
// section cards, recent activity and empty state links are checked without a build. Runs in CI.
const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const dir = fs.mkdtempSync(path.join(portalRoot, ".tmp-progress-"));
test.after(() => fs.rmSync(dir, { recursive: true, force: true }));
const require = createRequire(path.join(portalRoot, "package.json"));
const React = require("react");
const { renderToStaticMarkup } = require("react-dom/server");
const compile = (rel) =>
  ts.transpileModule(fs.readFileSync(path.join(portalRoot, rel), "utf-8"), {
    compilerOptions: { module: ts.ModuleKind.ES2022, target: ts.ScriptTarget.ES2022, jsx: ts.JsxEmit.ReactJSX },
  }).outputText;
const write = (name, text) => fs.writeFileSync(path.join(dir, name), text);

write("link.mjs", `import React from "react";\nexport default function Link({ href, children, ...rest }) { return React.createElement("a", { href, ...rest }, children); }\n`);
write("use-progress.mjs", `export const stub = { completed: {}, legacy: {} };
export function useProgress() {
  return {
    progress: { version: 1, completed: stub.completed, legacyCompleted: stub.legacy },
    completedCount: Object.keys(stub.completed).length,
    toggleComplete() {}, removeLegacy() {}, validateProgressFile() {}, importProgress() {},
  };
}\n`);
write("schema.mjs", `export const progressExportFileName = () => "p.json";\nexport const serializeProgressExport = () => "{}";\n`);
write("reset-storage.mjs", `export function browserStorage() { return null; }\nexport function resetAll() {}\n`);
write("sections.mjs", compile("src/lib/sections.ts"));
write("learning-path-data.mjs", compile("src/components/learning-paths/LearningPathData.ts"));
write("safe-storage.mjs", compile("src/lib/safe-storage.ts"));
write(
  "dash.mjs",
  compile("src/components/progress/ProgressDashboard.tsx")
    .replace('"next/link"', '"./link.mjs"')
    .replace('"./use-progress"', '"./use-progress.mjs"')
    .replace('"./reset-storage"', '"./reset-storage.mjs"')
    .replace('"@/lib/progress-schema"', '"./schema.mjs"')
    .replace('"@/lib/sections"', '"./sections.mjs"')
    .replace('"@/components/learning-paths/LearningPathData"', '"./learning-path-data.mjs"')
    .replace('"@/lib/safe-storage"', '"./safe-storage.mjs"')
);
const { ProgressDashboard } = await import(pathToFileURL(path.join(dir, "dash.mjs")).href);
const { stub } = await import(pathToFileURL(path.join(dir, "use-progress.mjs")).href);
const { PORTAL_SECTIONS } = await import(pathToFileURL(path.join(dir, "sections.mjs")).href);

const registryMap = {
  "theory-a": { id: "theory-a", title: "Theory A", category: "theory", href: "/theory/a" },
  "coding-b": { id: "coding-b", title: "Coding B", category: "coding-topic", href: "/coding/b" },
};
const render = () =>
  renderToStaticMarkup(
    React.createElement(ProgressDashboard, { knownIds: Object.keys(registryMap), registryMap, sections: PORTAL_SECTIONS })
  );
const links = (html) => [...html.matchAll(/<a [^>]*href="([^"]+)"[^>]*>([\s\S]*?)<\/a>/g)].map((m) => [m[1], m[2].replace(/<[^>]*>/g, "").trim()]);

test("each By Section card links to its section route", () => {
  stub.completed = {};
  const html = render();
  const section = html.slice(html.indexOf("By Section"), html.indexOf("Tracked separately"));
  const found = links(section);
  for (const label of ["Theory", "Coding Patterns"]) {
    const s = PORTAL_SECTIONS.find((x) => x.label === label);
    assert.ok(found.some(([href, text]) => href === s.href && text.includes(label)), `${label} card links to ${s.href}`);
  }
  assert.equal(found.length, 2, "only sections that have content get a card");
  const note = html.slice(html.indexOf("Tracked separately"), html.indexOf("Recent Activity"));
  assert.deepEqual(links(note), [["/interview", "Interview Mode"], ["/quizzes", "Quizzes"], ["/flashcards", "Flashcards"]]);
  assert.match(note, /interview step notes\/timers/);
});

test("the empty state links to Start here and the learning paths", () => {
  stub.completed = {};
  const html = render();
  const empty = html.slice(html.indexOf("No topics completed yet."), html.indexOf("</p>", html.indexOf("No topics completed yet.")));
  assert.deepEqual(links(empty), [["/start", "Start here"], ["/learning-paths", "pick a learning path"]]);
});

test("recent activity items link to their article, in newest-first order", () => {
  stub.completed = { "theory-a": "2026-01-01T00:00:00.000Z", "coding-b": "2026-02-01T00:00:00.000Z" };
  const html = render();
  const recent = html.slice(html.indexOf("Recent Activity"), html.indexOf("Learning paths"));
  assert.deepEqual(links(recent), [["/coding/b", "Coding B"], ["/theory/a", "Theory A"]]);
  assert.ok(!recent.includes("No topics completed yet."));
});

test("a completed item missing from the registry shows its id without a link", () => {
  stub.completed = { "gone-x": "2026-01-01T00:00:00.000Z" };
  const html = render();
  const recent = html.slice(html.indexOf("Recent Activity"), html.indexOf("Learning paths"));
  assert.deepEqual(links(recent), []);
  assert.ok(recent.includes("gone-x"));
});

test("learning paths block shows x/y per path and counts matching sdp-progress items", () => {
  stub.completed = { "lld-parking-lot": "2026-02-01T00:00:00.000Z" };
  const html = renderToStaticMarkup(
    React.createElement(ProgressDashboard, {
      knownIds: ["lld-parking-lot"],
      registryMap: {
        "lld-parking-lot": { id: "lld-parking-lot", title: "Parking Lot", category: "lld", href: "/lld/parking-lot" },
      },
      sections: PORTAL_SECTIONS,
    })
  );
  const pathsSection = html.slice(html.indexOf("Learning paths"));
  assert.ok(pathsSection.includes("Junior SDE (SDE I)"));
  assert.match(pathsSection, /1 \/ 10/);
});
