import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test from "node:test";
import { fileURLToPath } from "node:url";

const repoRoot = fileURLToPath(new URL("../../../", import.meta.url));
const SKIP_DIRS = new Set([".git", "node_modules", ".next", "out", "target", "build", "dist"]);

// A LaTeX escape such as \times, \text, \frac, \approx, \nabla or \rho that lost
// its backslash leaves a control character (tab, form feed, bell, newline,
// carriage return) in the Markdown. The page then shows "imes", "rac" or "ext"
// instead of the symbol.
const CONTROL = /[\x00-\x08\x0b\x0c\x0e-\x1f]/;
// \t + word, only on a line that holds math ($). Words: times, text, theta,
// rightarrow, nabla, tau, to, tilde, tan, tfrac, textbf.
const TAB_ESCAPE = /\t(imes|ext|heta|ightarrow|abla|au|o|ilde|an|frac|extbf)(?![A-Za-z])/;
// \n + word: a line that starts with the rest of \neq, \nabla, \neg, \nu.
const LF_ESCAPE = /^(eq|abla|eg|u)(?![A-Za-z])/;
// \r + word: \rho, \right, \rightarrow. A lone CR (not followed by LF) is the form
// of this damage that has no letters left to match.
const LONE_CR = /\r(?!$)/;

export function findCorruptEscapes(text) {
  const hits = [];
  const lines = text.split("\n");
  lines.forEach((raw, index) => {
    // CRLF files end each line with \r; only a CR inside the line is damage.
    const line = raw.endsWith("\r") ? raw.slice(0, -1) : raw;
    const isMath = line.includes("$");
    const prevMath = index > 0 && lines[index - 1].includes("$");
    if (
      CONTROL.test(line) ||
      LONE_CR.test(line) ||
      (isMath && TAB_ESCAPE.test(line)) ||
      (prevMath && isMath && LF_ESCAPE.test(line))
    ) {
      hits.push(index + 1);
    }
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

test("the detector flags each control character class", () => {
  for (const [name, ch] of [
    ["form feed", "\u000c"],
    ["bell", "\u0007"],
    ["backspace", "\u0008"],
    ["vertical tab", "\u000b"],
    ["SOH", "\u0001"],
    ["NUL", "\u0000"],
  ]) {
    assert.deepEqual(findCorruptEscapes(`ok\n$a ${ch}b$`), [2], name);
  }
});

test("the detector flags a tab that ate the backslash of each LaTeX word", () => {
  for (const word of ["imes", "ext", "heta", "ightarrow", "abla", "au", "o", "ilde", "an", "frac", "extbf"]) {
    assert.deepEqual(findCorruptEscapes(`ok\n$a \t${word}{x} b$`), [2], word);
  }
});

test("the detector flags a lone carriage return, a newline or a tab that ate a backslash", () => {
  assert.deepEqual(findCorruptEscapes("ok\nhides `\r` here"), [2]);
  assert.deepEqual(findCorruptEscapes("$x = 1 + \rho$ ok"), [1]);
  assert.deepEqual(findCorruptEscapes("$a\neq b$"), [2]);
});

test("the detector leaves clean text, tabs in code, tables and CRLF files alone", () => {
  assert.deepEqual(findCorruptEscapes("a $4 \\times 2$ and $\\nabla f$\nb"), []);
  assert.deepEqual(findCorruptEscapes("col1\tcol2\n\tindented code"), []);
  assert.deepEqual(findCorruptEscapes("a\tto the shop\n\ttotal"), []);
  assert.deepEqual(findCorruptEscapes("name\to be listed\ncol\tan item\n"), []);
  assert.deepEqual(findCorruptEscapes("line one\r\nline two\r\n$a \\times b$\r\n"), []);
  assert.deepEqual(findCorruptEscapes("$a$\nequal sign\n"), []);
  assert.deepEqual(findCorruptEscapes("$a$\nu is a letter\n"), []);
});

test("no Markdown file holds a control character from a broken LaTeX escape", () => {
  const offenders = [];
  let visited = 0;
  for (const file of markdownFiles(repoRoot)) {
    visited += 1;
    const lines = findCorruptEscapes(fs.readFileSync(file, "utf-8"));
    if (lines.length) offenders.push(`${path.relative(repoRoot, file)}:${lines.join(",")}`);
  }
  assert.ok(visited > 100, `scan visited only ${visited} Markdown files; check the repo root`);
  assert.deepEqual(offenders, []);
});
