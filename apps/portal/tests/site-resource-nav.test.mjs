import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

// Pure neighbour helpers for resource pages. No build needed, so CI runs this.
const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const dir = fs.mkdtempSync(path.join(os.tmpdir(), "portal-resnav-"));
test.after(() => fs.rmSync(dir, { recursive: true, force: true }));
const compile = (rel) =>
  ts.transpileModule(fs.readFileSync(path.join(portalRoot, rel), "utf-8"), {
    compilerOptions: { module: ts.ModuleKind.ES2022, target: ts.ScriptTarget.ES2022 },
  }).outputText;
fs.writeFileSync(path.join(dir, "neighbors.mjs"), compile("src/content/neighbors.ts"));
fs.writeFileSync(path.join(dir, "resource-nav.mjs"), compile("src/content/resource-nav.ts").replace('"./neighbors"', '"./neighbors.mjs"'));
const { resourceNav, categoryNav } = await import(pathToFileURL(path.join(dir, "resource-nav.mjs")).href);

const E = (categorySlug, slug) => ({ title: `T ${slug}`, href: `/resources/${categorySlug}/${slug}`, categorySlug });
// Categories are not contiguous in this list, to show the chain follows the category and not the list position.
const entries = [E("tips", "t1"), E("plans", "p1"), E("tips", "t2"), E("tips", "t3"), E("plans", "p2"), E("solo", "s1")];
const hrefs = (r) => [r.prev && r.prev.href, r.next && r.next.href];

test("a resource links to the previous and next resource of its own category, in list order", () => {
  assert.deepEqual(hrefs(resourceNav(entries, "/resources/tips/t2")), ["/resources/tips/t1", "/resources/tips/t3"]);
  assert.deepEqual(resourceNav(entries, "/resources/tips/t2").next, { href: "/resources/tips/t3", title: "T t3" });
});

test("the first and last resource of a category have no previous or no next, and never cross categories", () => {
  assert.deepEqual(hrefs(resourceNav(entries, "/resources/tips/t1")), [null, "/resources/tips/t2"]);
  assert.deepEqual(hrefs(resourceNav(entries, "/resources/tips/t3")), ["/resources/tips/t2", null]);
  assert.deepEqual(hrefs(resourceNav(entries, "/resources/plans/p1")), [null, "/resources/plans/p2"]);
  assert.deepEqual(hrefs(resourceNav(entries, "/resources/plans/p2")), ["/resources/plans/p1", null]);
  for (const e of entries) {
    const r = resourceNav(entries, e.href);
    for (const l of [r.prev, r.next]) if (l) assert.ok(l.href.startsWith(`/resources/${e.categorySlug}/`));
  }
});

test("a category with one resource, or an unknown href, has no neighbours", () => {
  assert.deepEqual(hrefs(resourceNav(entries, "/resources/solo/s1")), [null, null]);
  assert.deepEqual(hrefs(resourceNav(entries, "/resources/tips/zzz")), [null, null]);
  assert.deepEqual(hrefs(resourceNav([], "/resources/tips/t1")), [null, null]);
});

const cats = [{ slug: "a", label: "Cat A" }, { slug: "b", label: "Cat B" }, { slug: "c", label: "Cat C" }];

test("category pages link to the previous and next category in category order", () => {
  assert.deepEqual(hrefs(categoryNav(cats, "b")), ["/resources/a", "/resources/c"]);
  assert.deepEqual(hrefs(categoryNav(cats, "a")), [null, "/resources/b"]);
  assert.deepEqual(hrefs(categoryNav(cats, "c")), ["/resources/b", null]);
  assert.deepEqual(categoryNav(cats, "b").prev, { href: "/resources/a", title: "Cat A" });
  assert.deepEqual(hrefs(categoryNav(cats, "zzz")), [null, null]);
  assert.deepEqual(hrefs(categoryNav([cats[0]], "a")), [null, null]);
});
