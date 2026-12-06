import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test from "node:test";
import { fileURLToPath } from "node:url";

const repoRoot = fileURLToPath(new URL("../../../", import.meta.url));
const SKIP_DIRS = new Set([".git", "node_modules", ".next", "out", "target", "build", "dist"]);

// A LaTeX escape such as \times, \text, \frac or \approx that lost its backslash
// leaves a control character (tab, form feed, bell) in the Markdown. The page
// then shows "imes", "rac" or "ext" instead of the symbol.
const CONTROL = /[\x00-\x08\x0b\x0c\x0e-\x1f]/;
const TAB_ESCAPE = /\t(imes|ext|heta|ightarrow|abla)/;

export function findCorruptEscapes(text) {
  const hits = [];
  text.split("\n").forEach((line, index) => {
    if (CONTROL.test(line) || TAB_ESCAPE.test(line)) hits.push(index + 1);
  });
  return hits;
}

function* markdownFiles(dir) {
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    if (entry.isDirectory()) {
      if (!SKIP_DIRS.has(entry.name)) yield* markdownFiles(path.join(dir, entry.name));
    } else if (entry.name.endsWith(".md")) {
      yield path.join(dir, entry.name);
    }
  }
}

test("the detector flags corrupted LaTeX escapes", () => {
  assert.deepEqual(findCorruptEscapes("a $4 \\times 2$\nb"), []);
  assert.deepEqual(findCorruptEscapes("x\n$a \u0009imes b$"), [2]);
  assert.deepEqual(findCorruptEscapes("$^\u000crac{1}{2}$"), [1]);
  assert.deepEqual(findCorruptEscapes("$a ^\u0007pprox b$"), [1]);
  assert.deepEqual(findCorruptEscapes("col1\tcol2\n\tindented code"), []);
});

test("no Markdown file holds a control character from a broken LaTeX escape", () => {
  const offenders = [];
  for (const file of markdownFiles(repoRoot)) {
    const lines = findCorruptEscapes(fs.readFileSync(file, "utf-8"));
    if (lines.length) offenders.push(`${path.relative(repoRoot, file)}:${lines.join(",")}`);
  }
  assert.deepEqual(offenders, []);
});
