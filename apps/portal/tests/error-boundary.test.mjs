import assert from "node:assert/strict";
import fs from "node:fs";
import test from "node:test";
import { fileURLToPath } from "node:url";

const read = (rel) => fs.readFileSync(fileURLToPath(new URL(rel, import.meta.url)), "utf-8");

test("app error boundaries are client components with retry, home and reset actions", () => {
  for (const rel of ["../src/app/error.tsx", "../src/app/global-error.tsx"]) {
    const source = read(rel);
    assert.match(source, /^"use client";/);
    assert.match(source, /Something went wrong/);
    assert.match(source, /Try again/);
    assert.match(source, /Reset local data/);
    assert.match(source, /export default function/);
  }
});
