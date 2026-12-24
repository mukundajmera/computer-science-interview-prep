import assert from "node:assert/strict";
import fs from "node:fs";
import test from "node:test";

const read = (p) => fs.readFileSync(new URL(p, import.meta.url), "utf-8");

// Audit step 9d (P1-X05-F04): the page promised a Mid track that has no data.
test("learning-paths page names only audiences that have a track", () => {
  const page = read("../src/app/learning-paths/page.tsx");
  const data = read("../src/components/learning-paths/LearningPathData.ts");
  const ids = [...data.matchAll(/^\s{4}id: "([a-z]+)",\s*$/gm)].map((m) => m[1]);
  assert.deepEqual(ids, ["junior", "senior", "staff", "genai"]);
  const blurb = page.match(/tailored for ([^<{]*?)\.\s*</);
  assert.ok(blurb, "blurb found");
  assert.equal(/\bMid\b/.test(blurb[1]), false, blurb[1]);
  for (const word of ["Junior", "Senior", "Staff", "GenAI"]) assert.match(blurb[1], new RegExp(word));
  assert.equal(/\bMid\b/.test(page), false);
});

test("export: /learning-paths page text does not mention a Mid track", (t) => {
  const file = new URL("../out/learning-paths/index.html", import.meta.url);
  if (!fs.existsSync(file)) return t.diagnostic("apps/portal/out not built; export check skipped.");
  const html = read("../out/learning-paths/index.html").replace(/<script[\s\S]*?<\/script>/g, "");
  assert.match(html, /Targeted curriculum roadmaps tailored for Junior, Senior, Staff\+ engineers/);
  assert.equal(/Junior, Mid/.test(html), false);
});

// Audit step 9l (CORE-01-F12): Senior promised GenAI RAG and Staff+ promised agent orchestration with no GenAI item in either track.
function trackBlocks(data) {
  return data.split(/\n  \{\n    id: "/).slice(1).map((b) => ({ id: b.split('"')[0], desc: (b.match(/\n    description: "([^"]*)"/) ?? [])[1] ?? "", hrefs: [...b.matchAll(/href: "([^"]+)"/g)].map((m) => m[1]) }));
}

test("a track description mentions GenAI or agents only if the track links to /genai content", () => {
  const tracks = trackBlocks(read("../src/components/learning-paths/LearningPathData.ts"));
  assert.deepEqual(tracks.map((t) => t.id), ["junior", "senior", "staff", "genai"]);
  for (const t of tracks) {
    assert.ok(t.desc.length > 20, `${t.id} description parsed`);
    const claims = /GenAI|\bRAG\b|\bagent/i.test(t.desc);
    const hasGenai = t.hrefs.some((h) => h.startsWith("/genai"));
    assert.ok(!claims || hasGenai, `${t.id}: description claims GenAI/agent content with no /genai link`);
  }
});

test("export: /learning-paths text no longer promises GenAI RAG to Senior or agent orchestration to Staff+", (t) => {
  const file = new URL("../out/learning-paths/index.html", import.meta.url);
  if (!fs.existsSync(file)) return t.diagnostic("apps/portal/out not built; export check skipped.");
  const html = read("../out/learning-paths/index.html").replace(/<script[\s\S]*?<\/script>/g, "");
  assert.equal(html.includes("GenAI RAG systems"), false);
  assert.equal(html.includes("autonomous agent orchestration"), false);
});
import "./require-export.mjs";
