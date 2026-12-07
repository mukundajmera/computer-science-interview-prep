import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";
import { createRequire } from "node:module";

// Renders the real SiblingNav component to markup. Needs no build, so it runs in CI.
const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const dir = fs.mkdtempSync(path.join(portalRoot, ".tmp-sibnav-"));
test.after(() => fs.rmSync(dir, { recursive: true, force: true }));
const require = createRequire(path.join(portalRoot, "package.json"));
const React = require("react");
const { renderToStaticMarkup } = require("react-dom/server");

fs.writeFileSync(
  path.join(dir, "link.mjs"),
  `import React from "react";\nexport default function Link({ href, children, ...rest }) { return React.createElement("a", { href, ...rest }, children); }\n`
);
const src = fs.readFileSync(path.join(portalRoot, "src/components/content/SiblingNav.tsx"), "utf-8");
const js = ts
  .transpileModule(src, {
    compilerOptions: { module: ts.ModuleKind.ES2022, target: ts.ScriptTarget.ES2022, jsx: ts.JsxEmit.ReactJSX },
  })
  .outputText.replace('"next/link"', '"./link.mjs"')
fs.writeFileSync(path.join(dir, "SiblingNav.mjs"), js);
const { SiblingNav } = await import(pathToFileURL(path.join(dir, "SiblingNav.mjs")).href);

const render = (props) => renderToStaticMarkup(React.createElement(SiblingNav, props));
const hrefs = (html) => [...html.matchAll(/<a [^>]*href="([^"]+)"/g)].map((m) => m[1]);

test("SiblingNav renders previous, back and next in that order with labels and hrefs", () => {
  const html = render({
    kind: "interview",
    prev: { href: "/interview/hld/a", title: "A" },
    next: { href: "/interview/hld/c", title: "C" },
    backHref: "/interview",
    backLabel: "Interview Mode",
  });
  assert.deepEqual(hrefs(html), ["/interview/hld/a", "/interview", "/interview/hld/c"]);
  assert.match(html, /<nav[^>]*aria-label="interview navigation"/);
  assert.match(html, /<a [^>]*href="\/interview\/hld\/a"[^>]*aria-label="Previous interview: A"/);
  assert.match(html, /<a [^>]*href="\/interview\/hld\/c"[^>]*aria-label="Next interview: C"/);
  assert.match(html, /href="\/interview"[^>]*>Interview Mode</);
});

test("SiblingNav keeps the back link when there is no previous or no next", () => {
  const first = render({ kind: "quiz", prev: null, next: { href: "/q/b", title: "B" }, backHref: "/quizzes", backLabel: "All quizzes" });
  assert.deepEqual(hrefs(first), ["/quizzes", "/q/b"]);
  assert.ok(!first.includes("Previous quiz"));
  const last = render({ kind: "quiz", prev: { href: "/q/a", title: "A" }, next: null, backHref: "/quizzes", backLabel: "All quizzes" });
  assert.deepEqual(hrefs(last), ["/q/a", "/quizzes"]);
  assert.ok(!last.includes("Next quiz"));
  const only = render({ kind: "quiz", prev: null, next: null, backHref: "/quizzes", backLabel: "All quizzes" });
  assert.deepEqual(hrefs(only), ["/quizzes"]);
});
