import assert from "node:assert/strict";
import fs from "node:fs";
import test from "node:test";
import { fileURLToPath } from "node:url";

const css = fs.readFileSync(fileURLToPath(new URL("../src/app/globals.css", import.meta.url)), "utf-8");

// Long inline code, links and bold/span runs in rendered articles overflowed the 390px viewport
// because they have no break opportunities. The wrap rule must cover them inside .prose, must
// not reach pre (code blocks keep horizontal scroll), and must not reach table cells
// (anywhere-wrapping shrinks min-content widths and collapses table columns to one letter).
function findWrapRule() {
  const rules = [];
  for (const chunk of css.split("}")) {
    const open = chunk.lastIndexOf("{");
    if (open === -1) continue;
    const selector = chunk.slice(0, open).trim().split("\n").pop().trim();
    rules.push({ selector, declarations: chunk.slice(open + 1) });
  }
  return rules.filter((rule) => /overflow-wrap:\s*anywhere/.test(rule.declarations));
}

test("globals.css wraps inline code, links and bold/span text inside .prose", () => {
  const rules = findWrapRule();
  assert.equal(rules.length, 1, "expected exactly one overflow-wrap: anywhere rule");
  const [{ selector }] = rules;
  assert.match(selector, /^\.prose\s+:where\(/, "rule must be scoped to .prose");
  for (const element of ["code", "a", "strong", "b", "span"]) {
    assert.match(selector, new RegExp(`\\b${element}\\b`), `selector should cover <${element}>`);
  }
});

test("the wrap rule excludes pre code blocks", () => {
  const [{ selector, declarations }] = findWrapRule();
  assert.match(selector, /:not\(pre \*\)/, "selector must exclude descendants of pre");
  assert.doesNotMatch(declarations, /\bpre\b/, "declarations must not target pre");
});

test("the wrap rule excludes table cells so columns do not collapse", () => {
  const [{ selector }] = findWrapRule();
  assert.match(selector, /:not\(table \*\)/, "selector must exclude descendants of table");
});
