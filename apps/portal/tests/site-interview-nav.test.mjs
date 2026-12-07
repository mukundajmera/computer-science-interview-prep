import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

// Pure neighbour computation for interview sessions. Needs no build, so it runs in CI.
const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const dir = fs.mkdtempSync(path.join(os.tmpdir(), "portal-intnav-"));
test.after(() => fs.rmSync(dir, { recursive: true, force: true }));
for (const name of ["neighbors", "interview-nav"]) {
  const src = fs.readFileSync(path.join(portalRoot, `src/content/${name}.ts`), "utf-8");
  fs.writeFileSync(
    path.join(dir, `${name}.mjs`),
    ts
      .transpileModule(src, { compilerOptions: { module: ts.ModuleKind.ES2022, target: ts.ScriptTarget.ES2022 } })
      .outputText.replace('"./neighbors"', '"./neighbors.mjs"')
  );
}
const { interviewNav } = await import(pathToFileURL(path.join(dir, "interview-nav.mjs")).href);

// HLD is split into runs by other tracks, as in the real flat list.
const P = (type, slug) => ({ type, slug, title: `T ${slug}` });
const flat = [
  P("hld", "h1"), P("hld", "h2"),
  P("lld", "l1"), P("lld", "l2"),
  P("hld", "h3"),
  P("behavioral", "b1"), P("behavioral", "b2"),
  P("hld", "h4"),
  P("genai-hld", "g1"), P("genai-hld", "g2"),
  P("coding", "c1"), P("coding", "c2"),
];
const slugs = (r) => [r.prev && r.prev.href, r.next && r.next.href];

test("a track split into runs in the flat list is one chain", () => {
  assert.deepEqual(slugs(interviewNav(flat, "hld", "h2")), ["/interview/hld/h1", "/interview/hld/h3"]);
  assert.deepEqual(slugs(interviewNav(flat, "hld", "h3")), ["/interview/hld/h2", "/interview/hld/h4"]);
});

test("the first and last session of a track have no previous or no next", () => {
  assert.deepEqual(slugs(interviewNav(flat, "hld", "h1")), [null, "/interview/hld/h2"]);
  assert.deepEqual(slugs(interviewNav(flat, "hld", "h4")), ["/interview/hld/h3", null]);
  assert.deepEqual(slugs(interviewNav(flat, "lld", "l1")), [null, "/interview/lld/l2"]);
  assert.deepEqual(slugs(interviewNav(flat, "genai-hld", "g2")), ["/interview/genai-hld/g1", null]);
  assert.deepEqual(slugs(interviewNav(flat, "coding", "c1")), [null, "/interview/coding/c2"]);
  assert.deepEqual(slugs(interviewNav(flat, "coding", "c2")), ["/interview/coding/c1", null]);
});

test("no link ever crosses into another track, and links carry the title", () => {
  for (const p of flat) {
    const r = interviewNav(flat, p.type, p.slug);
    for (const l of [r.prev, r.next]) if (l) assert.ok(l.href.startsWith(`/interview/${p.type}/`));
  }
  assert.deepEqual(interviewNav(flat, "behavioral", "b2").prev, { href: "/interview/behavioral/b1", title: "T b1" });
  assert.deepEqual(interviewNav(flat, "behavioral", "b1").next, { href: "/interview/behavioral/b2", title: "T b2" });
});

test("a slug that exists only in another track, or an unknown slug, has no neighbours", () => {
  assert.deepEqual(slugs(interviewNav(flat, "lld", "h2")), [null, null]);
  assert.deepEqual(slugs(interviewNav(flat, "hld", "zzz")), [null, null]);
});
