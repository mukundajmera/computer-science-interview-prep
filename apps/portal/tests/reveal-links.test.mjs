import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const revealPanelPath = path.join(portalRoot, "src/components/content/RevealPanel.tsx");

async function loadRevealPanelHelpers() {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), "portal-reveal-links-"));
  const source = fs.readFileSync(revealPanelPath, "utf-8");
  const transpiled = ts.transpileModule(source, {
    compilerOptions: {
      esModuleInterop: true,
      jsx: ts.JsxEmit.React,
      module: ts.ModuleKind.ES2022,
      target: ts.ScriptTarget.ES2022,
    },
  }).outputText;

  fs.writeFileSync(
    path.join(dir, "react.mjs"),
    "export function useId() { return 'id'; }\nexport function useState(v) { return [v, () => {}]; }\n"
  );
  fs.writeFileSync(
    path.join(dir, "MarkdownRenderer.mjs"),
    "export function MarkdownRenderer() { return null; }\n"
  );
  const patched = transpiled
    .replace(/from\s+["']react["']/g, 'from "./react.mjs"')
    .replace(/from\s+["']@\/components\/content\/MarkdownRenderer["']/g, 'from "./MarkdownRenderer.mjs"');
  const outFile = path.join(dir, "RevealPanel.mjs");
  fs.writeFileSync(outFile, patched);

  try {
    return await import(pathToFileURL(outFile).href);
  } finally {
    fs.rmSync(dir, { recursive: true, force: true });
  }
}

function makeFakeContainer(hrefs) {
  const anchors = hrefs.map((href) => {
    let current = href;
    return {
      getAttribute(name) {
        return name === "href" ? current : null;
      },
      setAttribute(name, value) {
        if (name === "href") current = value;
      },
      get href() {
        return current;
      },
    };
  });

  return {
    anchors,
    container: {
      querySelectorAll(selector) {
        assert.equal(selector, "a[href]");
        return anchors;
      },
    },
  };
}

test("RevealPanel rewrites relative links against the reveal page before setHtml", () => {
  const source = fs.readFileSync(revealPanelPath, "utf-8");
  const rewriteIdx = source.indexOf("rewriteRevealLinks(revealContent, revealHref, window.location.href)");
  const setHtmlIdx = source.indexOf("setHtml(revealContent.innerHTML)");
  assert.ok(rewriteIdx !== -1, "toggleReveal should call rewriteRevealLinks");
  assert.ok(setHtmlIdx !== -1, "toggleReveal should call setHtml");
  assert.ok(rewriteIdx < setHtmlIdx, "rewriteRevealLinks must run before setHtml");
});

test("rewriteRevealLinks resolves interview solution links inside the GitHub Pages base path", async () => {
  const { rewriteRevealLinks } = await loadRevealPanelHelpers();
  const { anchors, container } = makeFakeContainer([
    "../../../../coding/binary-search/",
    "../../../../coding/binary-search/#template",
    "../../../../theory/algorithms/searching/?view=notes#bounds",
    "https://example.com/external",
    "#local-anchor",
  ]);

  rewriteRevealLinks(
    container,
    "../../../reveal/solution/coding/binary-search-pack/",
    "https://mukundajmera.github.io/computer-science-interview-prep/interview/coding/binary-search-pack/"
  );

  assert.deepEqual(
    anchors.map((a) => a.href),
    [
      "/computer-science-interview-prep/coding/binary-search/",
      "/computer-science-interview-prep/coding/binary-search/#template",
      "/computer-science-interview-prep/theory/algorithms/searching/?view=notes#bounds",
      "https://example.com/external",
      "#local-anchor",
    ]
  );
});

test("rewriteRevealLinks resolves quiz answer links and adds missing trailing slash on revealHref", async () => {
  const { rewriteRevealLinks } = await loadRevealPanelHelpers();
  const { anchors, container } = makeFakeContainer([
    "../../../hld-concepts/consistent-hashing/",
    "../../../hld-concepts/caching/#write-through",
    "./same-dir/",
  ]);

  rewriteRevealLinks(
    container,
    "../../reveal/quiz-answer/hld-concepts",
    "http://127.0.0.1:4173/computer-science-interview-prep/quizzes/hld-concepts/"
  );

  assert.deepEqual(
    anchors.map((a) => a.href),
    [
      "/computer-science-interview-prep/hld-concepts/consistent-hashing/",
      "/computer-science-interview-prep/hld-concepts/caching/#write-through",
      "/computer-science-interview-prep/reveal/quiz-answer/hld-concepts/same-dir/",
    ]
  );
});
