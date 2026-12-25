import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const repoRoot = path.resolve(portalRoot, "..", "..");

async function importDraftDetection() {
  const outputRoot = fs.mkdtempSync(path.join(os.tmpdir(), "coding-soon-stubs-"));
  const sourcePath = path.join(portalRoot, "src/content/draft-detection.ts");
  const source = fs.readFileSync(sourcePath, "utf-8");
  const transpiled = ts.transpileModule(source, {
    compilerOptions: {
      module: ts.ModuleKind.ES2022,
      target: ts.ScriptTarget.ES2022,
    },
  });
  const outputPath = path.join(outputRoot, "draft-detection.mjs");
  fs.writeFileSync(outputPath, transpiled.outputText);
  return import(pathToFileURL(outputPath).href);
}

test("coding hub labels every README stub as coming soon without a completion tick", async (t) => {
  const codingDir = path.join(repoRoot, "05-coding-problems");
  const stubs = [];
  const { isDraftContent } = await importDraftDetection();
  for (const topic of fs.readdirSync(codingDir, { withFileTypes: true })) {
    if (!topic.isDirectory()) continue;
    const readmePath = path.join(codingDir, topic.name, "README.md");
    if (!fs.existsSync(readmePath)) continue;
    const markdown = fs.readFileSync(readmePath, "utf-8");
    if (isDraftContent(markdown)) stubs.push(topic.name);
  }

  assert.ok(stubs.length > 0, "expected at least one coding README stub");

  const codingPage = fs.readFileSync(path.join(portalRoot, "src/app/coding/page.tsx"), "utf-8");
  const contentList = fs.readFileSync(
    path.join(portalRoot, "src/components/content/ContentList.tsx"),
    "utf-8"
  );
  assert.match(codingPage, /getDraftHrefs\(\)/);
  assert.match(codingPage, /draftHrefs\.has\(topic\.href\)/);
  assert.match(codingPage, /difficulty: isDraft \? undefined : topic\.difficulty/);
  assert.match(codingPage, /status: isDraft \? "Coming soon" : undefined/);
  assert.match(contentList, /item\.status/);

  const exportPath = path.join(portalRoot, "out/coding/index.html");
  if (!fs.existsSync(exportPath)) {
    t.diagnostic("apps/portal/out not built; checked the hub's draft-to-badge source contract.");
    return;
  }
  const html = fs.readFileSync(exportPath, "utf-8");
  for (const topic of stubs) {
    const card = html.match(new RegExp(`<a[^>]+href="[^"]*/coding/${topic}/?"[^>]*>[\\s\\S]*?<\\/a>`));
    assert.ok(card, `${topic} must remain linked from the coding hub`);
    assert.match(card[0], /Coming soon/i, `${topic} is missing its Coming soon badge`);
    assert.doesNotMatch(card[0], /✅|✓/, `${topic} must not show a completion tick`);
  }
});
