import assert from "node:assert/strict";
import fs from "node:fs";
import test from "node:test";

const FILES = [
  "../src/app/page.tsx",
  "../src/components/content/SectionCard.tsx",
  "../src/components/progress/ProgressDashboard.tsx",
  "../src/app/flashcards/[deck]/FlashcardViewer.tsx",
];

// Audit step 9i (P2 CORE-01-F04, F19; P1 FLASHCARDS-03-F04): light-only surface and text colours with no dark: variant,
// so light text (--foreground) sat on white in dark mode.
const RULES = [
  [/(?:^|\s)bg-(?:white|gray-(?:50|100|200)|amber-50)(?=\s|$)/, /(?:^|\s)dark:bg-/, "bg"],
  [/(?:^|\s)border-(?:gray-(?:200|300)|amber-200)(?=\s|$)/, /(?:^|\s)dark:border-/, "border"],
  [/(?:^|\s)text-(?:gray-(?:500|600|700|800)|amber-700)(?=\s|$)/, /(?:^|\s)dark:text-/, "text"],
  [/(?:^|\s)hover:bg-gray-\d+(?=\s|$)/, /(?:^|\s)dark:hover:bg-/, "hover:bg"],
  [/(?:^|\s)hover:text-gray-\d+(?=\s|$)/, /(?:^|\s)dark:hover:text-/, "hover:text"],
];

export function darkGaps(source) {
  const gaps = [];
  for (const m of source.matchAll(/"([^"\n]*)"/g)) {
    const s = m[1];
    for (const [light, dark, name] of RULES) {
      if (light.test(s) && !dark.test(s)) gaps.push(`${name}: ${s}`);
    }
  }
  return gaps;
}

test("the rule flags a light-only class string and accepts a paired one", () => {
  assert.equal(darkGaps('x="rounded bg-white p-3"').length, 1);
  assert.equal(darkGaps('x="rounded bg-white dark:bg-gray-900 p-3"').length, 0);
  assert.equal(darkGaps('x="text-gray-600"').length, 1);
  assert.equal(darkGaps('x="text-gray-600 dark:text-gray-300"').length, 0);
  assert.equal(darkGaps('x="border-gray-200"').length, 1);
  assert.equal(darkGaps('x="bg-blue-100 text-blue-800"').length, 0);
  assert.equal(darkGaps('x="bg-gray-200 dark:bg-gray-700 hover:bg-gray-300"').length, 1);
  assert.equal(darkGaps('x="bg-gray-200 dark:bg-gray-700 hover:bg-gray-300 dark:hover:bg-gray-600"').length, 0);
  assert.equal(darkGaps('x="hover:text-gray-900"').length, 1);
  assert.equal(darkGaps('x="text-amber-700"').length, 1);
});

test("home, section card, progress dashboard and flashcard viewer pair every light surface/border/text colour with a dark: variant", () => {
  for (const f of FILES) {
    const src = fs.readFileSync(new URL(f, import.meta.url), "utf-8");
    assert.deepEqual(darkGaps(src), [], f);
  }
});

// Export check: the rendered home page (needs a built out/; skipped otherwise, CI runs the source test above).
const HOME = new URL("../out/index.html", import.meta.url);
test("exported home page has no light-only bg/text class lists", { skip: !fs.existsSync(HOME) }, () => {
  const html = fs.readFileSync(HOME, "utf-8");
  const gaps = [];
  for (const m of html.matchAll(/class="([^"]*)"/g)) {
    for (const [light, dark, name] of RULES) {
      if (light.test(m[1]) && !dark.test(m[1])) gaps.push(`${name}: ${m[1]}`);
    }
  }
  assert.deepEqual(gaps, []);
});
