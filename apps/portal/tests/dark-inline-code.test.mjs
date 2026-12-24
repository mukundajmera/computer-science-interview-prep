import assert from "node:assert/strict";
import fs from "node:fs";
import test from "node:test";
import { fileURLToPath } from "node:url";

const rendererPath = fileURLToPath(
  new URL("../src/components/content/MarkdownRenderer.tsx", import.meta.url),
);

test("MarkdownRenderer pairs inline code light background with a dark mode override", () => {
  const source = fs.readFileSync(rendererPath, "utf-8");
  assert.match(source, /\bprose-code:bg-gray-100\b/);
  assert.match(source, /\bdark:prose-code:bg-gray-800\b/);
});
