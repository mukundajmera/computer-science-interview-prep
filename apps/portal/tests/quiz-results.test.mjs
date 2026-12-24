import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

async function transpileAndImport(relativeUrl, outName) {
  const outputRoot = fs.mkdtempSync(
    path.join(os.tmpdir(), "portal-quiz-results-test-")
  );
  const modulePath = fileURLToPath(new URL(relativeUrl, import.meta.url));
  const source = fs.readFileSync(modulePath, "utf-8");
  const transpiled = ts.transpileModule(source, {
    compilerOptions: {
      esModuleInterop: true,
      module: ts.ModuleKind.ES2022,
      target: ts.ScriptTarget.ES2022,
    },
  });
  fs.writeFileSync(
    path.join(outputRoot, "loader.mjs"),
    "export function loadFile() { return null; }\n"
  );
  const outFile = path.join(outputRoot, outName);
  fs.writeFileSync(
    outFile,
    transpiled.outputText.replace(
      /from ["']\.\/loader["']/g,
      'from "./loader.mjs"'
    )
  );
  return import(pathToFileURL(outFile).href);
}

test("every score maps to the band at its highest reached percentage threshold", async () => {
  const [{ bandForScore }, { extractScoreBands }] = await Promise.all([
    transpileAndImport("../src/app/quizzes/quiz-results.ts", "quiz-results.mjs"),
    transpileAndImport("../src/content/quiz-parser.ts", "quiz-parser.mjs"),
  ]);
  const readmePath = path.resolve(
    path.dirname(fileURLToPath(import.meta.url)),
    "../../../quizzes/README.md"
  );
  const readme = fs.readFileSync(readmePath, "utf-8");
  const bands = extractScoreBands(readme, "distributed-systems-core");

  for (let total = 20; total <= 74; total++) {
    for (let score = 0; score <= total; score++) {
      const band = bandForScore(bands, score, total);
      assert.ok(band, `expected a band for ${score}/${total}`);
      assert.ok(
        parseFloat(band.percentage) <= (score / total) * 100,
        `expected ${score}/${total} to meet ${band.percentage}`
      );
    }
  }
});

test("high scores on the affected quizzes show their intended assessments", async () => {
  const [{ bandForScore }, { extractScoreBands }] = await Promise.all([
    transpileAndImport("../src/app/quizzes/quiz-results.ts", "quiz-results.mjs"),
    transpileAndImport("../src/content/quiz-parser.ts", "quiz-parser.mjs"),
  ]);
  const readmePath = path.resolve(
    path.dirname(fileURLToPath(import.meta.url)),
    "../../../quizzes/README.md"
  );
  const readme = fs.readFileSync(readmePath, "utf-8");

  const distributedSystemsBands = extractScoreBands(
    readme,
    "distributed-systems-core"
  );
  const hldConceptsBands = extractScoreBands(readme, "hld-concepts");

  assert.equal(
    bandForScore(distributedSystemsBands, 40, 40)?.assessment,
    "Staff+ Level"
  );
  assert.equal(bandForScore(hldConceptsBands, 66, 74)?.assessment, "Good");
});
