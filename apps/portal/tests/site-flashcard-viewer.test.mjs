import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

/**
 * Behaviour test for the real FlashcardViewer.tsx, no DOM and no build. The
 * component is transpiled and run with a small hook runtime: useState keeps
 * slots, useEffect runs after each render, useCallback returns the function.
 * The element tree is read to find buttons and the counter, and handlers and
 * the window keydown listener are called as a browser would call them.
 * Stubbed: next/link, MarkdownRenderer, spaced-repetition (every card is due),
 * progress-schema, localStorage. So SM-2 scheduling and due-only filtering are
 * NOT exercised here.
 */
const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const dir = fs.mkdtempSync(path.join(os.tmpdir(), "portal-viewer-"));
test.after(() => fs.rmSync(dir, { recursive: true, force: true }));
const compile = (src) =>
  ts.transpileModule(src, {
    compilerOptions: { module: ts.ModuleKind.ES2022, target: ts.ScriptTarget.ES2022, jsx: ts.JsxEmit.React },
  }).outputText;
const write = (name, text) => fs.writeFileSync(path.join(dir, name), text);

write("react.mjs", `
export const runtime = { slots: [], i: 0, effects: [] };
export function useState(init) {
  const k = runtime.i++;
  if (!(k in runtime.slots)) runtime.slots[k] = typeof init === "function" ? init() : init;
  const set = (v) => { runtime.slots[k] = typeof v === "function" ? v(runtime.slots[k]) : v; };
  return [runtime.slots[k], set];
}
export function useEffect(fn) { runtime.effects.push(fn); }
export function useCallback(fn) { return fn; }
export function createElement(type, props, ...children) { return { type, props: { ...(props || {}), children } }; }
export default { createElement, useState, useEffect, useCallback };
`);
write("link.mjs", `export default function Link() { return null; }\n`);
write("md.mjs", `export function MarkdownRenderer() { return null; }\n`);
write("sr.mjs", `export function scheduleReview() { return {}; }\nexport function dueCardIds(_r, ids) { return ids; }\n`);
write("ps.mjs", `export function parseProgressState() { return {}; }\nexport const STORAGE_KEY = "k";\n`);
write("flashcards.mjs", ``);
write("flashcard-index.mjs", fs.existsSync(path.join(portalRoot, "src/lib/flashcard-index.ts"))
  ? compile(fs.readFileSync(path.join(portalRoot, "src/lib/flashcard-index.ts"), "utf-8"))
  : "");
const viewerSrc = fs.readFileSync(path.join(portalRoot, "src/app/flashcards/[deck]/FlashcardViewer.tsx"), "utf-8");
const map = {
  react: "./react.mjs",
  "next/link": "./link.mjs",
  "@/content/flashcards": "./flashcards.mjs",
  "@/components/content/MarkdownRenderer": "./md.mjs",
  "@/lib/spaced-repetition": "./sr.mjs",
  "@/lib/progress-schema": "./ps.mjs",
  "@/lib/flashcard-index": "./flashcard-index.mjs",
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
  const cards = Array.from({ length: count }, (_, n) => ({
    id: `c${n + 1}`, front: `q${n + 1}`, back: `a${n + 1}`, deck: "d", category: "x", frontHtml: `F${n + 1}`, backHtml: `B${n + 1}`,
  }));
  let tree;
  const render = () => {
    runtime.i = 0;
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
    counter: () => text(find((n) => n.type === "div" && /^\d+ \/ \d+$/.test(text(n).trim()))).trim(),
    card: () => find((n) => n.type === md && n.props.html.startsWith("F")).props.html,
    nextDisabled: () => this_button("Next →").props.disabled,
    button: (label) => find((n) => n.type === "button" && text(n).trim() === label),
    click(label) { this.button(label).props.onClick({ stopPropagation() {} }); render(); },
    key(code) { listeners.slice().forEach((fn) => fn({ code, preventDefault() {} })); render(); },
  };
}

test("the counter never runs past the deck size when pressing the right arrow on the last card", () => {
  const v = mount(3);
  assert.equal(v.counter(), "1 / 3");
  v.key("ArrowRight"); v.key("ArrowRight");
  assert.equal(v.counter(), "3 / 3");
  v.key("ArrowRight"); v.key("ArrowRight");
  assert.equal(v.counter(), "3 / 3");
});

test("grading the last card keeps the counter at N / N", () => {
  const v = mount(2);
  v.click("Next →");
  assert.equal(v.counter(), "2 / 2");
  for (const grade of ["Again", "Hard", "Good", "Easy"]) {
    v.click(grade);
    assert.equal(v.counter(), "2 / 2", `after ${grade}`);
  }
});

test("grading moves to the next card until the last, then stays", () => {
  const v = mount(3);
  v.click("Good");
  assert.equal(v.counter(), "2 / 3");
  v.click("Good");
  assert.equal(v.counter(), "3 / 3");
  v.click("Good");
  assert.equal(v.counter(), "3 / 3");
});

test("left arrow goes back one card and stops at the first", () => {
  const v = mount(3);
  v.key("ArrowRight");
  v.key("ArrowLeft");
  assert.equal(v.counter(), "1 / 3");
  v.key("ArrowLeft");
  assert.equal(v.counter(), "1 / 3");
});

test("a one-card deck stays at 1 / 1", () => {
  const v = mount(1);
  v.key("ArrowRight");
  v.click("Good");
  assert.equal(v.counter(), "1 / 1");
});

test("pressing past the last card does not bank extra steps: left arrow goes back exactly one card", () => {
  const v = mount(3);
  v.key("ArrowRight"); v.key("ArrowRight");
  v.key("ArrowRight"); v.key("ArrowRight"); v.key("ArrowRight");
  assert.equal(v.card(), "F3");
  v.key("ArrowLeft");
  assert.equal(v.counter(), "2 / 3");
  assert.equal(v.card(), "F2");
});

test("grading the last card then going back lands on the previous card", () => {
  const v = mount(2);
  v.click("Next →");
  v.click("Good"); v.click("Good");
  assert.equal(v.card(), "F2");
  v.click("← Prev");
  assert.equal(v.card(), "F1");
  assert.equal(v.counter(), "1 / 2");
});

test("the card shown follows the counter through the whole deck and Next is disabled only on the last card", () => {
  const v = mount(4);
  for (let n = 1; n <= 4; n++) {
    assert.equal(v.card(), `F${n}`);
    assert.equal(v.counter(), `${n} / 4`);
    assert.equal(v.nextDisabled(), n === 4, `next disabled at ${n}`);
    v.key("ArrowRight");
  }
  for (let n = 4; n >= 1; n--) {
    assert.equal(v.card(), `F${n}`);
    v.key("ArrowLeft");
  }
  assert.equal(v.card(), "F1");
});
