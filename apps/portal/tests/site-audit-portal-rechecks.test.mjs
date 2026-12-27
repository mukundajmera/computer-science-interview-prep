import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test from "node:test";
import { fileURLToPath } from "node:url";

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const read = (file) => fs.readFileSync(path.join(root, file), "utf8");

test("HLD concepts expose substantial companion lessons in the portal article", () => {
  const registry = read("src/content/registry.ts");
  const page = read("src/app/hld-concepts/[concept]/page.tsx");
  for (const doc of [
    "feature-store-architecture.md",
    "model-inference-serving.md",
    "COMPARISON.md",
    "PITFALLS.md",
    "FOLLOW-UPS.md",
    "distributed-tracing-opentelemetry.md",
    "README.md",
  ]) assert.ok(registry.includes(doc), `${doc} is registered`);
  assert.match(page, /concept\.docs\.supplemental/);
  assert.match(page, /sections=\{\[\.\.\.tabs, \.\.\.supplemental\]\}/);
});

test("GenAI HLD navigation uses the prerequisite order for serving and evaluation", () => {
  const order = read("src/content/prereq-order.ts");
  const registry = read("src/content/registry.ts");
  const sequence = [
    "document-qa-rag",
    "fine-tuning-pipeline",
    "llm-inference-serving-engine",
    "inference-serving-platform",
    "llm-eval-benchmark-platform",
  ];
  const positions = sequence.map((id) => order.indexOf(`"${id}"`));
  assert.ok(positions.every((position) => position >= 0));
  assert.deepEqual([...positions].sort((a, b) => a - b), positions);
  assert.match(registry, /genaiHLD: orderByLevel\(genaiHLD, \(\) => "", \(item\) => genaiHldRank\(folderOf\(item\)\), true\)/);
});

test("RoPE uses the established technical casing in generated titles", () => {
  assert.match(read("src/lib/slug-title.ts"), /rope: "RoPE"/);
});
