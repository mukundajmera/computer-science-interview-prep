import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test from "node:test";
import { fileURLToPath } from "node:url";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const runner = fs.readFileSync(
  path.join(portalRoot, "src/components/quiz/QuizRunner.tsx"),
  "utf-8"
);

test("missed-question retry preserves the missed ids and scores without saving an attempt", () => {
  assert.match(runner, /const \[retryIds, setRetryIds\] = useState<number\[\] \| null>\(null\)/);
  assert.match(runner, /const \[retryResult, setRetryResult\] = useState<\{ correct: number; total: number \} \| null>\(null\)/);
  assert.match(runner, /setRetryIds\(missed\)/);
  assert.match(runner, /missed\.forEach\(\(id\) => delete next\[id\]\)/);
  assert.match(runner, /\.filter\(\(q\) => retryIds === null \|\| retryIds\.includes\(q\.id\)\)/);
  assert.match(runner, /if \(retryIds !== null\) \{\s*setRetryResult\(\{ correct, total: questionsToScore\.length \}\);\s*return;\s*\}/);
  assert.match(runner, /Show all questions/);
  assert.match(runner, /\{retryResult\.correct\} of \{retryResult\.total\} missed now correct/);
});
