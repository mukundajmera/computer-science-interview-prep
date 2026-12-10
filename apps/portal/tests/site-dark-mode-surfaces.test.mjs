import assert from "node:assert/strict";
import fs from "node:fs";
import test from "node:test";

const FILES = [
  "../src/app/page.tsx",
  "../src/components/content/SectionCard.tsx",
  "../src/components/progress/ProgressDashboard.tsx",
  "../src/app/flashcards/[deck]/FlashcardViewer.tsx",
  // Leftovers from the same sweep: breadcrumb, article shell, quiz and interview
  // surfaces, flashcard catalog, progress and setup controls.
  "../src/components/layout/Breadcrumb.tsx",
  "../src/app/flashcards/[deck]/page.tsx",
  "../src/app/flashcards/FlashcardCatalog.tsx",
  "../src/app/flashcards/page.tsx",
  "../src/components/quiz/QuizRunner.tsx",
  "../src/components/interview/QuizViewer.tsx",
  "../src/components/interview/InterviewStepper.tsx",
  "../src/components/interview/interview-setup.tsx",
  "../src/components/content/ContentArticlePage.tsx",
  "../src/components/content/DiagramList.tsx",
  "../src/components/content/DifficultyBadge.tsx",
  "../src/components/content/RevealPanel.tsx",
  "../src/components/progress/MarkCompleteButton.tsx",
  "../src/components/progress/SectionProgressBadge.tsx",
  "../src/app/interview/page.tsx",
  "../src/app/not-found.tsx",
  "../src/app/start/page.tsx",
];

// Audit step 9i (P2 CORE-01-F04, F19; P1 FLASHCARDS-03-F04): light-only surface and text colours with no dark: variant,
// so light text (--foreground) sat on white in dark mode.
const RULES = [
  [/(?:^|\s)bg-(?:white|gray-(?:50|100|200)|amber-(?:50|100|200)|green-100|blue-(?:50|100)|yellow-100|orange-100)(?=\s|$)/, /(?:^|\s)dark:bg-/, "bg"],
  [/(?:^|\s)border-(?:gray-(?:200|300)|amber-200|blue-(?:200|500))(?=\s|$)/, /(?:^|\s)dark:border-/, "border"],
  [/(?:^|\s)text-(?:gray-(?:500|600|700|800|900)|amber-(?:700|900)|green-(?:700|800|900)|blue-(?:800|900)|yellow-800|orange-700)(?=\s|$)/, /(?:^|\s)dark:text-/, "text"],
  [/(?:^|\s)hover:bg-gray-\d+(?=\s|$)/, /(?:^|\s)dark:hover:bg-/, "hover:bg"],
  [/(?:^|\s)hover:text-gray-\d+(?=\s|$)/, /(?:^|\s)dark:hover:text-/, "hover:text"],
  [/(?:^|\s)text-red-(?:600|700|800)(?=\s|$)/, /(?:^|\s)dark:text-red-/, "text-red"],
  [/(?:^|\s)hover:text-red-(?:700|800)(?=\s|$)/, /(?:^|\s)dark:hover:text-red-/, "hover:text-red"],
  [/(?:^|\s)placeholder:text-/, /(?:^|\s)dark:placeholder:text-/, "placeholder"],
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
  assert.equal(darkGaps('x="bg-blue-100 text-blue-800"').length, 2);
  assert.equal(darkGaps('x="bg-blue-100 text-blue-800 dark:bg-blue-900 dark:text-blue-200"').length, 0);
  assert.equal(darkGaps('x="text-gray-900"').length, 1);
  assert.equal(darkGaps('x="text-amber-900 dark:text-amber-100"').length, 0);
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

test("every form field in these files pairs its background, text and placeholder for dark mode", () => {
  // A bare <input>/<textarea> keeps the browser's white background in dark mode, which
  // no class-string rule can see. interview-setup's search box and the stepper's notes
  // box were both left like that.
  const failures = [];
  for (const f of FILES) {
    const src = fs.readFileSync(new URL(f, import.meta.url), "utf-8");
    for (const m of src.matchAll(/<(input|textarea|select)\b[\s\S]*?\/>/g)) {
      const tag = m[0];
      const cls = tag.match(/className=("[^"]*"|\{[^}]*\})/);
      if (!cls) continue;
      const classes = cls[1];
      if (classes.includes('"hidden"')) continue;
      if (!/(?:^|[\s"{`])dark:bg-/.test(classes)) failures.push(`${f}: ${m[1]} has no dark:bg- (${classes.slice(0, 70)})`);
      if (/placeholder=/.test(tag) && !/dark:placeholder:/.test(classes)) failures.push(`${f}: ${m[1]} has no dark:placeholder:`);
    }
  }
  assert.deepEqual([...new Set(failures)], []);
});

// Contrast: every dark-mode text colour has to stay readable on the dark surfaces.
// Tailwind v3 palette values; the two surfaces are --background and --surface from
// globals.css `.dark`.
const DARK_SURFACE_WORST_CASE = "#111827";
const PALETTE = {
  white: "#ffffff",
  "gray-100": "#f3f4f6",
  "gray-200": "#e5e7eb",
  "gray-300": "#d1d5db",
  "gray-400": "#9ca3af",
  "gray-700": "#374151",
  "gray-800": "#1f2937",
  "gray-900": "#111827",
  "gray-950": "#030712",
  "red-200": "#fecaca",
  "red-300": "#fca5a5",
  "red-400": "#f87171",
  "red-700": "#b91c1c",
  "red-900": "#7f1d1d",
  "amber-300": "#fcd34d",
  "amber-400": "#fbbf24",
  "amber-800": "#92400e",
  "amber-900": "#78350f",
  "blue-100": "#dbeafe",
  "blue-200": "#bfdbfe",
  "blue-300": "#93c5fd",
  "blue-400": "#60a5fa",
  "cyan-300": "#67e8f9",
  "emerald-300": "#6ee7b7",
  "indigo-100": "#e0e7ff",
  "indigo-200": "#c7d2fe",
  "orange-200": "#fed7aa",
  "orange-300": "#fdba74",
  "orange-900": "#7c2d12",
  "amber-100": "#fef3c7",
  "green-100": "#dcfce7",
  "green-200": "#bbf7d0",
  "green-300": "#86efac",
  "green-900": "#14532d",
  "yellow-200": "#fef08a",
  "yellow-900": "#713f12",
  "blue-900": "#1e3a8a",
  "purple-300": "#d8b4fe",
  "rose-300": "#fda4af",
};

function luminance(hex) {
  const [r, g, b] = hex
    .replace("#", "")
    .match(/../g)
    .map((pair) => {
      const value = parseInt(pair, 16) / 255;
      return value <= 0.03928 ? value / 12.92 : ((value + 0.055) / 1.055) ** 2.4;
    });
  return 0.2126 * r + 0.7152 * g + 0.0722 * b;
}

export function contrastRatio(a, b) {
  const [light, dark] = [luminance(a), luminance(b)].sort((x, y) => y - x);
  return (light + 0.05) / (dark + 0.05);
}

function classStrings(dir) {
  const out = [];
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    const full = `${dir}/${entry.name}`;
    if (entry.isDirectory()) {
      if (entry.name === "node_modules" || entry.name.startsWith(".")) continue;
      out.push(...classStrings(full));
      continue;
    }
    if (!/\.(tsx|ts)$/.test(entry.name)) continue;
    for (const m of fs.readFileSync(full, "utf-8").matchAll(/"([^"\n]*)"/g)) out.push(m[1]);
  }
  return out;
}

test("every dark-mode text colour reaches 4.5:1 on the dark surface", () => {
  const failures = [];
  for (const classes of classStrings(new URL("../src", import.meta.url).pathname)) {
    for (const m of classes.matchAll(/(?:^|\s)dark:text-([a-z]+-\d+|white)(?=\s|$)/g)) {
      const hex = PALETTE[m[1]];
      if (!hex) {
        failures.push(`dark:text-${m[1]}: no palette value in this test`);
        continue;
      }
      const ratio = contrastRatio(hex, DARK_SURFACE_WORST_CASE);
      if (ratio < 4.5) failures.push(`dark:text-${m[1]} is ${ratio.toFixed(2)}:1 on ${DARK_SURFACE_WORST_CASE}`);
    }
  }
  assert.deepEqual([...new Set(failures)], []);
});

test("dark-mode text on a dark-mode tinted chip stays readable", () => {
  const failures = [];
  for (const classes of classStrings(new URL("../src", import.meta.url).pathname)) {
    const bg = classes.match(/(?:^|\s)dark:bg-([a-z]+-\d+)(?=\s|$)/);
    const text = classes.match(/(?:^|\s)dark:text-([a-z]+-\d+|white)(?=\s|$)/);
    if (!bg || !text) continue;
    const bgHex = PALETTE[bg[1]];
    const textHex = PALETTE[text[1]];
    if (!bgHex || !textHex) continue;
    const ratio = contrastRatio(textHex, bgHex);
    if (ratio < 4.5) failures.push(`${text[0].trim()} on ${bg[0].trim()} is ${ratio.toFixed(2)}:1`);
  }
  assert.deepEqual([...new Set(failures)], []);
});

test("contrastRatio matches known values", () => {
  assert.ok(Math.abs(contrastRatio("#ffffff", "#000000") - 21) < 0.01);
  assert.ok(Math.abs(contrastRatio("#9ca3af", "#111827") - 6.99) < 0.02);
  assert.ok(Math.abs(contrastRatio("#f87171", "#111827") - 6.41) < 0.02);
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
