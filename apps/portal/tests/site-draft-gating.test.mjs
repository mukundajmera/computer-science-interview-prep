import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

const repoRoot = path.resolve(
  path.dirname(fileURLToPath(import.meta.url)),
  "..",
  "..",
  ".."
);

async function importDraftDetection() {
  const outputRoot = fs.mkdtempSync(
    path.join(os.tmpdir(), "portal-draft-gating-test-")
  );
  const modulePath = fileURLToPath(
    new URL("../src/content/draft-detection.ts", import.meta.url)
  );
  const source = fs.readFileSync(modulePath, "utf-8");
  const transpiled = ts.transpileModule(source, {
    compilerOptions: {
      esModuleInterop: true,
      module: ts.ModuleKind.ES2022,
      target: ts.ScriptTarget.ES2022,
    },
  });
  const outFile = path.join(outputRoot, "draft-detection.mjs");
  fs.writeFileSync(outFile, transpiled.outputText);
  return import(pathToFileURL(outFile).href);
}

test("fewer than 25 non-blank lines is a draft", async () => {
  const { isDraftContent } = await importDraftDetection();
  const stub = "# Stub\n\n" + Array.from({ length: 20 }, (_, i) => `line ${i}`).join("\n");
  assert.equal(isDraftContent(stub), true);
});

test("25 or more non-blank lines of real content is not a draft", async () => {
  const { isDraftContent } = await importDraftDetection();
  const page = "# Real\n\n" + Array.from({ length: 30 }, (_, i) => `content ${i}`).join("\n");
  assert.equal(isDraftContent(page), false);
});

test("a page whose only content is a coming-soon marker is a draft", async () => {
  const { isDraftContent } = await importDraftDetection();
  const marker = "# Title\n\n" + Array.from({ length: 26 }, () => "🔜").join("\n\n");
  assert.equal(isDraftContent(marker), true);
  const words = "# Title\n\n" + Array.from({ length: 26 }, () => "Coming Soon").join("\n\n");
  assert.equal(isDraftContent(words), true);
});

test("marker text inside real content does not make a draft", async () => {
  const { isDraftContent } = await importDraftDetection();
  const page =
    "# Real\n\n" +
    Array.from({ length: 29 }, (_, i) => `content ${i}`).join("\n") +
    "\nComing Soon: extra chapter\n";
  assert.equal(isDraftContent(page), false);
});

test("frontmatter does not count toward the line threshold", async () => {
  const { countNonBlankLines, isDraftContent } = await importDraftDetection();
  const doc = "---\nminutes: 5\ndifficulty: 1\n---\n# T\n\nbody\n";
  assert.equal(countNonBlankLines(doc), 6); // frontmatter lines still counted as file lines
  assert.equal(isDraftContent(doc), true); // 7 < 25 regardless
});

test("named stub projects in the repo are detected as drafts", async () => {
  const { isDraftContent } = await importDraftDetection();
  const stubs = [
    "06-genai-systems/02-llm-hld-projects/llm-evaluation-safety-platform/PROBLEM.md",
    "06-genai-systems/02-llm-hld-projects/llm-safety-eval-platform/PROBLEM.md",
  ];
  for (const rel of stubs) {
    const full = path.join(repoRoot, rel);
    if (!fs.existsSync(full)) continue;
    assert.equal(isDraftContent(fs.readFileSync(full, "utf-8")), true, rel);
  }
});

test("a substantial repo page is not a draft", async () => {
  const { isDraftContent } = await importDraftDetection();
  const full = path.join(repoRoot, "02-lld-projects/parking-lot/PROBLEM.md");
  assert.equal(isDraftContent(fs.readFileSync(full, "utf-8")), false);
});
