import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const repoRoot = path.resolve(portalRoot, "../..");
const dir = fs.mkdtempSync(path.join(os.tmpdir(), "portal-pat-"));
async function load(name) {
  const src = fs.readFileSync(path.join(portalRoot, `src/content/${name}.ts`), "utf-8");
  fs.writeFileSync(
    path.join(dir, `${name}.mjs`),
    ts.transpileModule(src, {
      compilerOptions: { module: ts.ModuleKind.ES2022, target: ts.ScriptTarget.ES2022 },
    }).outputText
  );
  return import(pathToFileURL(path.join(dir, `${name}.mjs`)).href);
}
const { PATTERN_ORDER } = await load("prereq-order");
const { PATTERN_LEVELS } = await load("unit-levels");
const RANK = { beginner: 0, intermediate: 1, advanced: 2 };
const at = (key) => PATTERN_ORDER.indexOf(key);
const slug = (name) =>
  name.toLowerCase().replace(/&/g, "and").replace(/[^a-z0-9]+/g, "-").replace(/^-|-$/g, "");

test("the pattern order names every pattern folder exactly once", () => {
  const all = [];
  for (const cat of ["creational", "structural", "behavioral"]) {
    for (const e of fs.readdirSync(path.join(repoRoot, "01-design-patterns", cat), { withFileTypes: true })) {
      if (e.isDirectory()) all.push(`${cat}/${e.name}`);
    }
  }
  assert.equal(all.length, 23);
  assert.deepEqual([...PATTERN_ORDER].sort(), all.sort());
});

function readmeOrder(cat) {
  const md = fs.readFileSync(path.join(repoRoot, "01-design-patterns", cat, "README.md"), "utf-8");
  const part = md.split("## 🎓 Recommended Learning Order")[1].split(/\n## /)[0];
  return [...part.matchAll(/^\d+\.\s+\*\*([^*]+)\*\*/gm)].map((m) => `${cat}/${slug(m[1])}`);
}

test("creational and behavioral follow their category README's Recommended Learning Order", () => {
  for (const cat of ["creational", "behavioral"]) {
    const expected = readmeOrder(cat);
    assert.ok(expected.length >= 5, `${cat}: README list not parsed`);
    assert.deepEqual(
      PATTERN_ORDER.filter((k) => k.startsWith(`${cat}/`)),
      expected
    );
  }
});

test("structural follows the Phase 1 to 4 sequence of the top-level patterns README", () => {
  const md = fs.readFileSync(path.join(repoRoot, "01-design-patterns/README.md"), "utf-8");
  const phases = md.split("## 🎯 Recommended Learning Order")[1];
  const names = [...phases.matchAll(/```text\n([^`]+)```/g)]
    .flatMap((m) => m[1].split("→").map((n) => slug(n)))
    .filter((n) => ["adapter", "bridge", "composite", "decorator", "facade", "flyweight", "proxy"].includes(n));
  assert.equal(names.length, 7);
  assert.deepEqual(
    PATTERN_ORDER.filter((k) => k.startsWith("structural/")),
    names.map((n) => `structural/${n}`)
  );
});

test("exported pattern pages: each category chain is level first, then the editorial order", (t) => {
  const outDir = path.join(portalRoot, "out");
  if (!fs.existsSync(outDir)) return t.diagnostic("apps/portal/out not built; chain check skipped.");
  const BASE = "/computer-science-interview-prep";
  const nextOf = (route) => {
    const html = fs.readFileSync(path.join(outDir, route, "index.html"), "utf-8");
    const m = html.match(/<a [^>]*aria-label="Next article: [^"]*"[^>]*>/);
    const href = m && (m[0].match(/href="([^"]+)"/) || [])[1];
    return href ? href.slice(BASE.length) : null;
  };
  for (const cat of ["creational", "structural", "behavioral"]) {
    const expected = PATTERN_ORDER.filter((k) => k.startsWith(`${cat}/`)).sort(
      (a, b) => RANK[PATTERN_LEVELS[a]] - RANK[PATTERN_LEVELS[b]] || at(a) - at(b)
    );
    for (let i = 0; i < expected.length - 1; i += 1) {
      assert.equal(nextOf(`/patterns/${expected[i]}/`), `/patterns/${expected[i + 1]}/`, expected[i]);
    }
  }
});
import "./require-export.mjs";
