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

test("root layout gives the AppShell <main> element the skip-link target id", () => {
  const source = readSource("../src/app/layout.tsx");

  assert.match(source, /next\/script/);
  assert.match(source, /setAttribute\("id", "main-content"\)/);
});

test("the shell keeps header and main landmarks", () => {
  const source = readSource("../src/components/layout/AppShell.tsx");

  assert.match(source, /<header/);
  assert.match(source, /<main/);
});

test("/start-here is a static-export-friendly redirect to /start", () => {
  const source = readSource("../src/app/start-here/page.tsx");

  assert.match(source, /router\.replace\("\/start"\)/);
  assert.match(source, /href="\/start"/);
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
