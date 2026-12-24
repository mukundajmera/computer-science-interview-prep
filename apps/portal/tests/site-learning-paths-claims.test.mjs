import assert from "node:assert/strict";
import fs from "node:fs";
import test from "node:test";

const read = (p) => fs.readFileSync(new URL(p, import.meta.url), "utf-8");

// Audit step 9d (P1-X05-F04): the page promised a Mid track that has no data.
test("learning-paths page names only audiences that have a track", () => {
  const page = read("../src/app/learning-paths/page.tsx");
  const data = read("../src/components/learning-paths/LearningPathData.ts");
  const ids = [...data.matchAll(/^\s{4}id: "([a-z]+)",\s*$/gm)].map((m) => m[1]);
  assert.deepEqual(ids, ["junior", "mid", "senior", "staff", "genai"]);
  const blurb = page.match(/tailored for ([^<{]*?)\.\s*</);
  assert.ok(blurb, "blurb found");
  for (const word of ["Junior", "Mid", "Senior", "Staff", "GenAI"]) assert.match(blurb[1], new RegExp(word));
  assert.equal(/\bMid\b/.test(page), true);
});

test("export: /learning-paths page text mentions the Mid track", (t) => {
  const file = new URL("../out/learning-paths/index.html", import.meta.url);
  if (!fs.existsSync(file)) return t.diagnostic("apps/portal/out not built; export check skipped.");
  const html = read("../out/learning-paths/index.html").replace(/<script[\s\S]*?<\/script>/g, "");
  assert.match(html, /Targeted curriculum roadmaps tailored for Junior, Mid, Senior, Staff\+ engineers/);
});

// Audit step 9l (CORE-01-F12): Senior promised GenAI RAG and Staff+ promised agent orchestration with no GenAI item in either track.
function trackBlocks(data) {
  return data.split(/\n  \{\n    id: "/).slice(1).map((b) => ({ id: b.split('"')[0], desc: (b.match(/\n    description: "([^"]*)"/) ?? [])[1] ?? "", hrefs: [...b.matchAll(/href: "([^"]+)"/g)].map((m) => m[1]) }));
}

test("a track description mentions GenAI or agents only if the track links to /genai content", () => {
  const tracks = trackBlocks(read("../src/components/learning-paths/LearningPathData.ts"));
  assert.deepEqual(tracks.map((t) => t.id), ["junior", "mid", "senior", "staff", "genai"]);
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
