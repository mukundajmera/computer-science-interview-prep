import assert from "node:assert/strict";
import fs from "node:fs";
import test from "node:test";

// Audit step 9m (CODING-02-F05): 08-dfs/PROBLEMS.md "Path Sum" pointed at lc-0064-minimum-path-sum.
const root = new URL("../../../05-coding-problems/", import.meta.url);
const read = (p) => fs.readFileSync(new URL(p, root), "utf-8");

export function practiceLinks(md) {
  const out = [];
  let title = null;
  for (const line of md.split("\n")) {
    const h = line.match(/^## \d+\. (.+)$/);
    if (h) title = h[1].trim();
    const p = line.match(/^\*\*Practice:\*\* \[([^\]]+)\]\(([^)]+)\)/);
    if (p && title) out.push({ title, label: p[1], target: p[2] });
  }
  return out;
}

test("practiceLinks pairs a problem title with its Practice link", () => {
  assert.deepEqual(practiceLinks("## 3. Path Sum\n\n**Practice:** [a](../x/README.md)\n"), [{ title: "Path Sum", label: "a", target: "../x/README.md" }]);
});

test("08-dfs Path Sum links to lc-0112-path-sum, and the target exists", () => {
  const links = practiceLinks(read("08-dfs/PROBLEMS.md"));
  const ps = links.find((l) => l.title === "Path Sum");
  assert.ok(ps, "Path Sum entry found");
  assert.equal(ps.target, "../problem-bank/lc-0112-path-sum/README.md");
  assert.ok(fs.existsSync(new URL(ps.target.replace("../", ""), root)));
});

test("every 08-dfs Practice link resolves to an existing problem-bank README", () => {
  for (const l of practiceLinks(read("08-dfs/PROBLEMS.md"))) {
    assert.ok(fs.existsSync(new URL(l.target.replace("../", ""), root)), `${l.title}: ${l.target}`);
    assert.equal(l.target, `../problem-bank/${l.label}/README.md`, `${l.title}: label and target agree`);
  }
});

test("each 08-dfs Practice link slug matches its problem title words", () => {
  const norm = (s) => s.toLowerCase().replace(/[^a-z0-9]+/g, "-");
  for (const l of practiceLinks(read("08-dfs/PROBLEMS.md"))) {
    assert.equal(l.label.replace(/^lc-\d+-/, ""), norm(l.title), `${l.title} -> ${l.label}`);
  }
});
