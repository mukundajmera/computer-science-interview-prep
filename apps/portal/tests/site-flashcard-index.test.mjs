import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const dir = fs.mkdtempSync(path.join(os.tmpdir(), "portal-fcindex-"));
test.after(() => fs.rmSync(dir, { recursive: true, force: true }));
const src = fs.readFileSync(path.join(portalRoot, "src/lib/flashcard-index.ts"), "utf-8");
fs.writeFileSync(
  path.join(dir, "i.mjs"),
  ts.transpileModule(src, { compilerOptions: { module: ts.ModuleKind.ES2022, target: ts.ScriptTarget.ES2022 } }).outputText
);
const { clampIndex, nextIndex, indexAfterGrade } = await import(pathToFileURL(path.join(dir, "i.mjs")).href);

test("clampIndex keeps the position inside the list", () => {
  assert.equal(clampIndex(2, 5), 2);
  assert.equal(clampIndex(5, 5), 4);
  assert.equal(clampIndex(9, 5), 4);
  assert.equal(clampIndex(-3, 5), 0);
  assert.equal(clampIndex(3, 0), 0);
});

test("nextIndex moves one card and stops at the last", () => {
  assert.equal(nextIndex(0, 3), 1);
  assert.equal(nextIndex(2, 3), 2);
  assert.equal(nextIndex(0, 1), 0);
  assert.equal(nextIndex(0, 0), 0);
});

test("indexAfterGrade: outside due-only the position advances and stops at the last", () => {
  assert.equal(indexAfterGrade(0, false, 5, 5), 1);
  assert.equal(indexAfterGrade(4, false, 5, 5), 4);
});

test("indexAfterGrade: in due-only, a card that left the list keeps the position, clamped", () => {
  assert.equal(indexAfterGrade(0, true, 5, 4), 0);
  assert.equal(indexAfterGrade(2, true, 5, 4), 2);
  assert.equal(indexAfterGrade(4, true, 5, 4), 3);
  assert.equal(indexAfterGrade(0, true, 1, 0), 0);
});

test("indexAfterGrade: in due-only, a card that stays due advances", () => {
  assert.equal(indexAfterGrade(0, true, 5, 5), 1);
  assert.equal(indexAfterGrade(4, true, 5, 5), 4);
});
