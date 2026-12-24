import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

/**
 * Test harness for the real FlashcardViewer.tsx, no DOM and no build. The
 * component is transpiled and run with a small hook runtime: useState keeps
 * slots, useEffect runs after a render when its deps changed, useCallback
 * returns the function. The element tree is read to find buttons, the counter
 * and the shown card; handlers and the window keydown listener are called as a
 * browser would call them.
 * Always stubbed: next/link, MarkdownRenderer, progress-schema, localStorage.
 * spaced-repetition is the real SM-2 module when `realSpacedRepetition` is set,
 * otherwise a stub where every card is always due.
 */
export async function loadViewerHarness({ realSpacedRepetition = false } = {}) {
const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "../..");
const dir = fs.mkdtempSync(path.join(os.tmpdir(), "portal-viewer-"));
const compile = (src) =>
  ts.transpileModule(src, {
    compilerOptions: { module: ts.ModuleKind.ES2022, target: ts.ScriptTarget.ES2022, jsx: ts.JsxEmit.React },
  }).outputText;
const write = (name, text) => fs.writeFileSync(path.join(dir, name), text);

write("react.mjs", `
export const runtime = { slots: [], i: 0, e: 0, deps: [], effects: [] };
export function useState(init) {
  const k = runtime.i++;
  if (!(k in runtime.slots)) runtime.slots[k] = typeof init === "function" ? init() : init;
  const set = (v) => { runtime.slots[k] = typeof v === "function" ? v(runtime.slots[k]) : v; };
  return [runtime.slots[k], set];
}
export function useEffect(fn, deps) {
  const k = runtime.e++;
  const prev = runtime.deps[k];
  const same = prev && deps && prev.length === deps.length && deps.every((d, n) => Object.is(d, prev[n]));
  runtime.deps[k] = deps;
  if (!same) runtime.effects.push(fn);
}
export function useCallback(fn) { return fn; }
export function createElement(type, props, ...children) { return { type, props: { ...(props || {}), children } }; }
export default { createElement, useState, useEffect, useCallback };
`);
write("link.mjs", `export default function Link() { return null; }\n`);
write("md.mjs", `export function MarkdownRenderer() { return null; }\n`);
write("sr.mjs", realSpacedRepetition
  ? compile(fs.readFileSync(path.join(portalRoot, "src/lib/spaced-repetition.ts"), "utf-8"))
  : `export function scheduleReview() { return {}; }\nexport function dueCardIds(_r, ids) { return ids; }\n`);
write("ps.mjs", `export function parseProgressState() { return {}; }\nexport const STORAGE_KEY = "k";\n`);
write("flashcards.mjs", ``);
write("flashcard-index.mjs", fs.existsSync(path.join(portalRoot, "src/lib/flashcard-index.ts"))
  ? compile(fs.readFileSync(path.join(portalRoot, "src/lib/flashcard-index.ts"), "utf-8"))
  : "");
write("safe-storage.mjs", compile(fs.readFileSync(path.join(portalRoot, "src/lib/safe-storage.ts"), "utf-8")));
write(
  "reset-storage.mjs",
  compile(fs.readFileSync(path.join(portalRoot, "src/components/progress/reset-storage.ts"), "utf-8"))
    .replace('"@/lib/progress-schema"', '"./ps.mjs"')
);
const viewerSrc = fs.readFileSync(path.join(portalRoot, "src/app/flashcards/[deck]/FlashcardViewer.tsx"), "utf-8");
const map = {
  react: "./react.mjs",
  "next/link": "./link.mjs",
  "@/content/flashcards": "./flashcards.mjs",
  "@/components/content/MarkdownRenderer": "./md.mjs",
  "@/lib/spaced-repetition": "./sr.mjs",
  "@/lib/progress-schema": "./ps.mjs",
  "@/lib/flashcard-index": "./flashcard-index.mjs",
  "@/lib/safe-storage": "./safe-storage.mjs",
  "@/components/progress/reset-storage": "./reset-storage.mjs",
};
let js = compile(viewerSrc);
js = js.replace(/from "([^"]+)"/g, (m, spec) => {
  assert.ok(spec in map, `unmapped import ${spec}`);
  return `from "${map[spec]}"`;
});
write("viewer.mjs", `import React from "./react.mjs";\n${js}`);

const listeners = [];
globalThis.window = { addEventListener: (_t, fn) => listeners.push(fn), removeEventListener() {} };
globalThis.localStorage = { getItem: () => null, setItem() {} };
const { runtime } = await import(pathToFileURL(path.join(dir, "react.mjs")).href);
const { MarkdownRenderer: md } = await import(pathToFileURL(path.join(dir, "md.mjs")).href);
const { FlashcardViewer } = await import(pathToFileURL(path.join(dir, "viewer.mjs")).href);

function mount(count) {
  runtime.slots = [];
  runtime.deps = [];
  const cards = Array.from({ length: count }, (_, n) => ({
    id: `c${n + 1}`, front: `q${n + 1}`, back: `a${n + 1}`, deck: "d", category: "x", frontHtml: `F${n + 1}`, backHtml: `B${n + 1}`,
  }));
  let tree;
  const render = () => {
    runtime.i = 0;
    runtime.e = 0;
    runtime.effects = [];
    listeners.length = 0;
    tree = FlashcardViewer({ deckId: "d", cards });
    runtime.effects.forEach((fn) => fn());
    return tree;
  };
  render();
  const walk = (node, visit) => {
    if (node == null || typeof node !== "object") return;
    if (Array.isArray(node)) return node.forEach((n) => walk(n, visit));
    visit(node);
    walk(node.props && node.props.children, visit);
  };
  const text = (node) => {
    let out = "";
    const go = (n) => {
      if (n == null || typeof n === "boolean") return;
      if (typeof n === "string" || typeof n === "number") out += n;
      else if (Array.isArray(n)) n.forEach(go);
      else if (n.props) go(n.props.children);
    };
    go(node);
    return out;
  };
  const this_button = (label) => find((n) => n.type === "button" && text(n).trim() === label);
  const find = (pred) => { let hit = null; walk(tree, (n) => { if (!hit && pred(n)) hit = n; }); return hit; };
  return {
    html: () => text(tree),
    flip() {
      find((n) => n.type === "div" && String(n.props.className || "").includes("cursor-pointer")).props.onClick();
      render();
    },
    isFlipped: () => {
      const inner = find((n) => n.type === "div" && n.props.style && n.props.style.transformStyle === "preserve-3d");
      return inner.props.style.transform === "rotateY(180deg)";
    },
    counter: () => text(find((n) => n.type === "div" && /^\d+ \/ \d+$/.test(text(n).trim()))).trim(),
    card: () => find((n) => n.type === md && n.props.html.startsWith("F")).props.html,
    nextDisabled: () => this_button("Next →").props.disabled,
    button: (label) => find((n) => n.type === "button" && text(n).trim() === label),
    click(label) { this.button(label).props.onClick({ stopPropagation() {} }); render(); },
    key(code, eventInit = {}) {
      let prevented = false;
      listeners.slice().forEach((fn) => fn({ code, preventDefault() { prevented = true; }, ...eventInit }));
      render();
      return { prevented };
    },
  };
}

  return { mount, dispose: () => fs.rmSync(dir, { recursive: true, force: true }) };
}
