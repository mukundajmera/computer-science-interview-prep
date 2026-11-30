import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";

const portalRoot = fileURLToPath(new URL("..", import.meta.url));
const checkerUrl = pathToFileURL(
  path.join(portalRoot, "scripts", "check-static-export.mjs")
).href;

const {
  measureRouteJs,
  validateJsBudget,
  validateJsBaseline,
  loadJsBaseline,
  writeJsBaseline,
  JS_BASELINE_SLACK_PERCENT,
} = await import(checkerUrl);

function makeExportTree(t) {
  const rootDir = fs.mkdtempSync(path.join(os.tmpdir(), "site-size-gate-"));
  t.after(() => fs.rmSync(rootDir, { recursive: true, force: true }));

  const chunkDir = path.join(rootDir, "_next", "static", "chunks");
  fs.mkdirSync(chunkDir, { recursive: true });
  fs.mkdirSync(path.join(rootDir, "progress"), { recursive: true });

  // 1,000-byte shared chunk and a 500-byte page chunk.
  fs.writeFileSync(path.join(chunkDir, "shared.js"), "a".repeat(1000));
  fs.writeFileSync(path.join(chunkDir, "page.js"), "b".repeat(500));

  fs.writeFileSync(
    path.join(rootDir, "index.html"),
    '<html><head><script src="/_next/static/chunks/shared.js"></script></head></html>'
  );
  // References the shared chunk twice (counted once) plus its own chunk.
  fs.writeFileSync(
    path.join(rootDir, "progress", "index.html"),
    '<html><head><script src="/_next/static/chunks/shared.js"></script>' +
      '<script src="/_next/static/chunks/shared.js"></script>' +
      '<script src="/_next/static/chunks/page.js"></script></head></html>'
  );

  return { rootDir, chunkDir };
}

test("measureRouteJs sums each distinct chunk once per route", (t) => {
  const { rootDir } = makeExportTree(t);
  const measured = measureRouteJs(rootDir);

  assert.equal(measured.get("index.html"), 1000);
  assert.equal(measured.get("progress/index.html"), 1500);
});

test("validateJsBaseline passes at and under the 15 percent slack", (t) => {
  const { rootDir } = makeExportTree(t);

  // limit for 1500 is ceil(1500 * 1.15) = 1725; the route measures 1500.
  assert.doesNotThrow(() =>
    validateJsBaseline(rootDir, { "progress/index.html": 1500 })
  );
  // A baseline of 1304 has limit ceil(1304 * 1.15) = 1500, exactly the
  // measured size, and only growth strictly over the limit fails.
  assert.doesNotThrow(() =>
    validateJsBaseline(rootDir, { "progress/index.html": 1304 })
  );
});

test("validateJsBaseline fails over slack, naming route and numbers", (t) => {
  const { rootDir } = makeExportTree(t);

  // limit for 1303 is ceil(1303 * 1.15) = 1499, under the measured 1500.
  assert.throws(
    () => validateJsBaseline(rootDir, { "progress/index.html": 1303 }),
    (error) => {
      assert.match(error.message, /Per-route JavaScript baseline exceeded/);
      assert.match(error.message, /progress\/index\.html/);
      assert.match(error.message, /1500 bytes/);
      assert.match(error.message, /baseline of 1303 bytes/);
      assert.match(error.message, /limit 1499 bytes/);
      assert.match(error.message, /--rebaseline/);
      return true;
    }
  );
});

test("validateJsBaseline ignores routes missing from the baseline or export", (t) => {
  const { rootDir } = makeExportTree(t);

  assert.doesNotThrow(() =>
    validateJsBaseline(rootDir, { "removed-page/index.html": 1 })
  );
  assert.doesNotThrow(() => validateJsBaseline(rootDir, {}));
  assert.doesNotThrow(() => validateJsBaseline(rootDir, null));
});

test("writeJsBaseline and loadJsBaseline round-trip the measurement", (t) => {
  const { rootDir } = makeExportTree(t);
  const baselinePath = path.join(rootDir, "baseline.json");

  const recorded = writeJsBaseline(rootDir, baselinePath);
  assert.equal(recorded, 2);

  const baseline = loadJsBaseline(baselinePath);
  assert.deepEqual(baseline, {
    "index.html": 1000,
    "progress/index.html": 1500,
  });
  assert.doesNotThrow(() => validateJsBaseline(rootDir, baseline));
});

test("loadJsBaseline returns null when no baseline file exists", (t) => {
  const { rootDir } = makeExportTree(t);
  assert.equal(loadJsBaseline(path.join(rootDir, "missing.json")), null);
});

test("validateJsBudget still fails a route over the absolute budget", (t) => {
  const { rootDir } = makeExportTree(t);

  assert.throws(
    () => validateJsBudget(rootDir, 1200),
    /progress\/index\.html: 1500 bytes of JavaScript exceeds the 1200 byte budget/
  );
  assert.doesNotThrow(() => validateJsBudget(rootDir, 1500));
});

test("slack percent constant is 15", () => {
  assert.equal(JS_BASELINE_SLACK_PERCENT, 15);
});
