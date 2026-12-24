import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test from "node:test";
import { fileURLToPath } from "node:url";

function readSource(relativePath) {
  return fs.readFileSync(fileURLToPath(new URL(relativePath, import.meta.url)), "utf-8");
}

test("root layout renders a visible-on-focus skip link to #main-content", () => {
  const source = readSource("../src/app/layout.tsx");

  assert.match(source, /href="#main-content"/);
  assert.match(source, /Skip to main content/);
  assert.match(source, /sr-only/);
  assert.match(source, /focus:not-sr-only/);
});

test("the AppShell <main> element carries the skip-link target id in server-rendered markup", () => {
  const shell = readSource("../src/components/layout/AppShell.tsx");
  const layout = readSource("../src/app/layout.tsx");

  assert.match(shell, /<main id="main-content" tabIndex={-1}/);
  // Audit step 9e (X03-F01): the id used to be added by an afterInteractive script, so the link did nothing before hydration.
  assert.equal(/main-content-landmark/.test(layout), false);
  assert.equal(/setAttribute\("id", "main-content"\)/.test(layout), false);
});

test("the shell keeps header and main landmarks", () => {
  const source = readSource("../src/components/layout/AppShell.tsx");

  assert.match(source, /<header/);
  assert.match(source, /<main/);
});

test("/start-here is a static-export-friendly redirect to /start", () => {
  const source = readSource("../src/app/start-here/page.tsx");

  assert.match(source, /httpEquiv="refresh" content="0;url=\.\.\/start\/"/);
  assert.match(source, /href="\/start"/);
  assert.match(source, /index: false/);
  assert.match(source, /pageMetadata\(\s*"\/start"/);
  assert.doesNotMatch(source, /LevelAssessment/);
  assert.doesNotMatch(source, /StudyTrackSelector/);
  assert.doesNotMatch(source, /redirect\(/); // no server redirect
});

test("no page or component links to the retired /start-here route", () => {
  const srcRoot = fileURLToPath(new URL("../src", import.meta.url));
  const offenders = [];

  function scan(dir) {
    for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
      const full = path.join(dir, entry.name);
      if (entry.isDirectory()) {
        if (entry.name === "start-here") continue; // the redirect page itself
        scan(full);
        continue;
      }
      if (!/\.(ts|tsx|js|jsx|mjs)$/.test(entry.name)) continue;
      const text = fs.readFileSync(full, "utf-8");
      if (/["'`]\/start-here/.test(text)) offenders.push(full);
    }
  }
  scan(srcRoot);

  assert.deepEqual(offenders, []);
});

test("route manifest does not list the retired /start-here route", () => {
  const source = readSource("../src/content/route-manifest.ts");

  assert.doesNotMatch(source, /start-here/);
});

test("export: every page with the skip link has a static <main id=main-content> target", (t) => {
  const out = fileURLToPath(new URL("../out", import.meta.url));
  if (!fs.existsSync(out)) return t.diagnostic("apps/portal/out not built; export check skipped.");
  const missing = [];
  let withLink = 0;
  const walk = (dir) => {
    for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
      const p = `${dir}/${entry.name}`;
      if (entry.isDirectory()) { if (entry.name !== "_next") walk(p); continue; }
      if (!entry.name.endsWith(".html")) continue;
      const html = fs.readFileSync(p, "utf-8").replace(/<script[\s\S]*?<\/script>/g, "");
      if (!html.includes('href="#main-content"')) continue;
      withLink++;
      if (!/<main[^>]*\bid="main-content"/.test(html)) missing.push(p.slice(out.length));
    }
  };
  walk(out);
  assert.ok(withLink > 100, `expected many pages with the skip link, saw ${withLink}`);
  assert.deepEqual(missing.slice(0, 10), []);
});
import "./require-export.mjs";
