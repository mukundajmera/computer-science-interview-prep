import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import fs from "node:fs";
import path from "node:path";
import test from "node:test";
import { fileURLToPath } from "node:url";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const repoRoot = path.resolve(portalRoot, "..", "..");

// Audit step 8d (P1-THEORY-10 rule): a heading with no text and no deeper child heading is removed.
// A heading directly followed by a deeper heading is a parent heading and is not a defect.
// Audit step 9n: the last group labels that this test used to allowlist (the Junior/Mid/Senior/Staff
// question groups, the "<Tech> Overview" lead-ins, "Code Paths" and the quiz "Answers" title) are now
// rendered as bold paragraphs instead of headings, so the allowlist is gone and no heading is exempt.
const DEMOTED_LABELS = [
  ...["bridge", "composite", "facade"].flatMap((p) =>
    ["Junior Level", "Mid Level", "Senior Level", "Staff Level"].map((h) => [`01-design-patterns/structural/${p}/THEORY.md`, h]),
  ),
  ["02-lld-projects/distributed-counter/CODE-WALKTHROUGH.md", "Code Paths"],
  ["03-hld-concepts/distributed-coordination/THEORY.md", "ZooKeeper Overview"],
  ["03-hld-concepts/nosql-databases/THEORY.md", "Cassandra Overview"],
  ["03-hld-concepts/nosql-databases/THEORY.md", "DynamoDB Overview"],
  ["03-hld-concepts/relational-databases/THEORY.md", "PostgreSQL Overview"],
  ["03-hld-concepts/search-systems/THEORY.md", "Elasticsearch Overview"],
  ["03-hld-concepts/stream-processing/THEORY.md", "Flink Overview"],
  ["quizzes/answers/message-queues-streaming-answers.md", "Answers"],
];

export function scan(files) {
  const empty = [];
  for (const f of files) {
    const lines = fs.readFileSync(path.join(repoRoot, f), "utf-8").split("\n");
    let fence = false;
    const heads = [];
    lines.forEach((l, i) => {
      if (l.trim().startsWith("```")) fence = !fence;
      if (fence) return;
      const m = /^(#{1,6})\s+(.*)/.exec(l);
      if (m) heads.push({ i, level: m[1].length, title: m[2].trim() });
    });
    heads.forEach((h, k) => {
      const end = k + 1 < heads.length ? heads[k + 1].i : lines.length;
      const body = lines.slice(h.i + 1, end).filter((x) => x.trim() && !/^(---|\*\*\*|___)$/.test(x.trim()));
      if (body.length) return;
      const next = heads[k + 1];
      if (next && next.level > h.level) return; // parent heading
      empty.push({ key: `${f}|${h.title}`, line: h.i + 1, sameLevelNext: Boolean(next) });
    });
  }
  return empty;
}

const files = execFileSync("git", ["ls-files", "*.md"], { cwd: repoRoot, encoding: "utf-8" })
  .split("\n")
  .filter((f) => f && !f.startsWith("docs/") && !f.includes("node_modules/"));

test("no markdown heading is empty", () => {
  assert.deepEqual(scan(files), []);
});

test("the demoted group labels still show their text, as a bold paragraph and not a heading", () => {
  for (const [f, label] of DEMOTED_LABELS) {
    const lines = fs.readFileSync(path.join(repoRoot, f), "utf-8").split("\n");
    assert.ok(lines.includes(`**${label}**`), `${f}: "${label}" is not a bold paragraph`);
    assert.ok(!lines.some((l) => /^#{1,6}\s/.test(l) && l.replace(/^#{1,6}\s+/, "").trim() === label), `${f}: "${label}" is still a heading`);
  }
});
