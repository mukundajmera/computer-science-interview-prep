import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

async function importTypeScriptModule(relativePath) {
  const outputRoot = fs.mkdtempSync(path.join(os.tmpdir(), "portal-safe-storage-"));
  const modulePath = fileURLToPath(new URL(relativePath, import.meta.url));
  const source = fs.readFileSync(modulePath, "utf-8");
  const transpiled = ts.transpileModule(source, {
    compilerOptions: {
      esModuleInterop: true,
      module: ts.ModuleKind.ES2022,
      target: ts.ScriptTarget.ES2022,
    },
  });
  const outputPath = path.join(
    outputRoot,
    path.basename(relativePath).replace(/\.ts$/, ".mjs")
  );
  fs.writeFileSync(outputPath, transpiled.outputText);
  return import(pathToFileURL(outputPath).href);
}

const { readArray, readRecord } = await importTypeScriptModule(
  "../src/lib/safe-storage.ts"
);

function withMockStorage(store) {
  const previousWindow = globalThis.window;
  const previousStorage = Object.getOwnPropertyDescriptor(
    globalThis,
    "localStorage"
  );
  const storage = {
    getItem(key) {
      return Object.prototype.hasOwnProperty.call(store, key) ? store[key] : null;
    },
  };
  globalThis.window = { localStorage: storage };
  Object.defineProperty(globalThis, "localStorage", {
    value: storage,
    configurable: true,
    writable: true,
  });

  return () => {
    globalThis.window = previousWindow;
    if (previousStorage) {
      Object.defineProperty(globalThis, "localStorage", previousStorage);
    } else {
      delete globalThis.localStorage;
    }
  };
}

const isRecordItem = (value) =>
  typeof value === "object" && value !== null && !Array.isArray(value);

const isBoolean = (value) => typeof value === "boolean";

test("readArray returns [] for missing, null, wrong-type, [null], and broken JSON", () => {
  const restore = withMockStorage({
    nullVal: "null",
    strVal: '"x"',
    objVal: "{}",
    arrWithNull: "[null]",
    brokenVal: "{broken",
    mixedVal: '[null, "x", {"id": 1}]',
  });

  try {
    assert.deepEqual(readArray("missing", isRecordItem), []);
    assert.deepEqual(readArray("nullVal", isRecordItem), []);
    assert.deepEqual(readArray("strVal", isRecordItem), []);
    assert.deepEqual(readArray("objVal", isRecordItem), []);
    assert.deepEqual(readArray("arrWithNull", isRecordItem), []);
    assert.deepEqual(readArray("brokenVal", isRecordItem), []);
    assert.deepEqual(readArray("mixedVal", isRecordItem), [{ id: 1 }]);
  } finally {
    restore();
  }
});

test("readRecord returns {} for missing, null, wrong-type, [null], and broken JSON", () => {
  const restore = withMockStorage({
    nullVal: "null",
    strVal: '"x"',
    objVal: "{}",
    arrWithNull: "[null]",
    brokenVal: "{broken",
    validVal: '{"a": true, "b": "bad"}',
  });

  try {
    assert.deepEqual(readRecord("missing"), {});
    assert.deepEqual(readRecord("nullVal"), {});
    assert.deepEqual(readRecord("strVal"), {});
    assert.deepEqual(readRecord("objVal"), {});
    assert.deepEqual(readRecord("arrWithNull"), {});
    assert.deepEqual(readRecord("brokenVal"), {});
    assert.deepEqual(readRecord("validVal"), { a: true, b: "bad" });
    assert.deepEqual(readRecord("validVal", isBoolean), { a: true });
  } finally {
    restore();
  }
});

test("readArray and readRecord return empty defaults when localStorage access throws", () => {
  const previousWindow = globalThis.window;
  const previousStorage = Object.getOwnPropertyDescriptor(
    globalThis,
    "localStorage"
  );

  globalThis.window = {
    get localStorage() {
      throw new Error("SecurityError: blocked");
    },
  };
  Object.defineProperty(globalThis, "localStorage", {
    get() {
      throw new Error("SecurityError: blocked");
    },
    configurable: true,
  });

  try {
    assert.deepEqual(readArray("k", isRecordItem), []);
    assert.deepEqual(readRecord("k"), {});
  } finally {
    globalThis.window = previousWindow;
    if (previousStorage) {
      Object.defineProperty(globalThis, "localStorage", previousStorage);
    } else {
      delete globalThis.localStorage;
    }
  }
});
