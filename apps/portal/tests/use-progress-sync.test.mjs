import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const dir = fs.mkdtempSync(path.join(os.tmpdir(), "portal-use-progress-sync-"));
const prevWindow = globalThis.window;

test.after(() => {
  if (prevWindow === undefined) {
    delete globalThis.window;
  } else {
    globalThis.window = prevWindow;
  }
  fs.rmSync(dir, { recursive: true, force: true });
});

const compile = (rel) =>
  ts.transpileModule(fs.readFileSync(path.join(portalRoot, rel), "utf-8"), {
    compilerOptions: {
      esModuleInterop: true,
      module: ts.ModuleKind.ES2022,
      target: ts.ScriptTarget.ES2022,
    },
  }).outputText;

const write = (name, text) => fs.writeFileSync(path.join(dir, name), text);

write(
  "react.mjs",
  `let current = null;

export function createInstance() {
  return { slots: [], i: 0, e: 0, deps: [], cleanups: [], effects: [] };
}

export function withInstance(inst, fn) {
  const prev = current;
  current = inst;
  inst.i = 0;
  inst.e = 0;
  inst.effects = [];
  let result;
  try {
    result = fn();
  } finally {
    current = prev;
  }
  for (const { index, create } of inst.effects) {
    if (typeof inst.cleanups[index] === "function") {
      inst.cleanups[index]();
    }
    inst.cleanups[index] = create();
  }
  return result;
}

export function unmountInstance(inst) {
  for (const cleanup of inst.cleanups) {
    if (typeof cleanup === "function") cleanup();
  }
  inst.cleanups = [];
}

export function useState(init) {
  const inst = current;
  const k = inst.i++;
  if (!(k in inst.slots)) {
    inst.slots[k] = typeof init === "function" ? init() : init;
  }
  const set = (v) => {
    inst.slots[k] = typeof v === "function" ? v(inst.slots[k]) : v;
  };
  return [inst.slots[k], set];
}

export function useMemo(fn, deps) {
  const inst = current;
  const k = inst.i++;
  const entry = inst.slots[k];
  if (
    entry &&
    deps &&
    entry.deps &&
    entry.deps.length === deps.length &&
    deps.every((d, idx) => Object.is(d, entry.deps[idx]))
  ) {
    return entry.value;
  }
  const value = fn();
  inst.slots[k] = { value, deps };
  return value;
}

export function useCallback(fn, deps) {
  return useMemo(() => fn, deps);
}

export function useEffect(fn, deps) {
  const inst = current;
  const k = inst.e++;
  const prev = inst.deps[k];
  const same =
    prev &&
    deps &&
    prev.length === deps.length &&
    deps.every((d, idx) => Object.is(d, prev[idx]));
  inst.deps[k] = deps;
  if (!same) {
    inst.effects.push({ index: k, create: fn });
  }
}
`
);

write("progress-schema.mjs", compile("src/lib/progress-schema.ts"));
write(
  "use-progress.mjs",
  compile("src/components/progress/use-progress.ts")
    .replace('"react"', '"./react.mjs"')
    .replace('"../../lib/progress-schema"', '"./progress-schema.mjs"')
);

const { createInstance, withInstance, unmountInstance } = await import(
  pathToFileURL(path.join(dir, "react.mjs")).href
);
const { useProgress } = await import(
  pathToFileURL(path.join(dir, "use-progress.mjs")).href
);

function flushMicrotasks() {
  return new Promise((resolve) => queueMicrotask(resolve));
}

test("separate useProgress instances stay in sync in the same tab", async () => {
  const bus = new EventTarget();
  const store = new Map();
  globalThis.window = {
    localStorage: {
      getItem: (k) => (store.has(k) ? store.get(k) : null),
      setItem: (k, v) => {
        store.set(k, String(v));
      },
      removeItem: (k) => {
        store.delete(k);
      },
    },
    addEventListener: bus.addEventListener.bind(bus),
    removeEventListener: bus.removeEventListener.bind(bus),
    dispatchEvent: bus.dispatchEvent.bind(bus),
  };

  const buttonInst = createInstance();
  const badgeInst = createInstance();

  const button = withInstance(buttonInst, () => useProgress());
  let badge = withInstance(badgeInst, () => useProgress());

  assert.equal(badge.completedCount, 0);
  assert.equal(badge.isCompleted("theory-a"), false);

  button.toggleComplete("theory-a");
  await flushMicrotasks();

  badge = withInstance(badgeInst, () => useProgress());
  assert.equal(badge.completedCount, 1);
  assert.equal(badge.isCompleted("theory-a"), true);

  button.toggleComplete("theory-a");
  await flushMicrotasks();

  badge = withInstance(badgeInst, () => useProgress());
  assert.equal(badge.completedCount, 0);
  assert.equal(badge.isCompleted("theory-a"), false);

  unmountInstance(badgeInst);
  button.toggleComplete("theory-b");
  await flushMicrotasks();

  const stale = badgeInst.slots.find((slot) => slot && typeof slot === "object" && slot.completed);
  assert.equal(Object.keys(stale.completed).length, 0);
  unmountInstance(buttonInst);
});
