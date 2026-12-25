import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test from "node:test";
import { fileURLToPath } from "node:url";

const outDir = fileURLToPath(new URL("../out", import.meta.url));

function stripDynamicMarkup(html) {
  return html
    .replace(/<script[\s\S]*?<\/script>/g, "")
    .replace(/<style[\s\S]*?<\/style>/g, "");
}

function walkIndexHtml(dir) {
  if (!fs.existsSync(dir)) return [];
  return fs.readdirSync(dir, { withFileTypes: true }).flatMap((entry) => {
    const fullPath = path.join(dir, entry.name);
    if (entry.isDirectory()) return walkIndexHtml(fullPath);
    return entry.isFile() && entry.name === "index.html" ? [fullPath] : [];
  });
}

/**
 * Plain (non-emoji) fragment check. Emoji headings written in the GitHub style
 * (leading hyphen like `#-design-patterns-deep-dive` or percent-encoded
 * variation selectors like `%EF%B8%8F`) are tracked separately by WG-029.
 */
function isPlainFragment(fragment) {
  if (!fragment) return false;
  if (fragment.startsWith("-")) return false;
  if (/%[0-9a-f]{2}/i.test(fragment)) return false;
  return /^[a-z0-9][a-z0-9_-]*$/i.test(fragment);
}

function extractProseHtml(dom) {
  const blocks = [];
  for (const match of dom.matchAll(
    /<article\b[^>]*\bclass="prose\b[^"]*"[^>]*>([\s\S]*?)<\/article>/g
  )) {
    blocks.push(match[1]);
  }
  return blocks.join("\n");
}

function checkPageAnchors(relativeFile, html, violations) {
  const dom = stripDynamicMarkup(html);
  const proseHtml = extractProseHtml(dom);
  if (!proseHtml) return;

  const headingIds = new Set();
  for (const heading of proseHtml.matchAll(
    /<h([1-6])([^>]*)>([\s\S]*?)<\/h\1>/g
  )) {
    const id = (heading[2].match(/\sid="([^"]+)"/) || [])[1];
    if (!id) {
      violations.push(`${relativeFile}: <h${heading[1]}> missing id`);
      continue;
    }
    if (headingIds.has(id)) {
      violations.push(`${relativeFile}: duplicate heading id #${id}`);
    }
    headingIds.add(id);
  }

  // Diagram blocks sit outside the prose box but are valid in-page targets.
  for (const diagram of dom.matchAll(/<div id="(diagram-[^"]+)"/g)) {
    headingIds.add(diagram[1]);
  }

  for (const link of proseHtml.matchAll(/<a\b[^>]*\shref="#([^"]*)"[^>]*>/g)) {
    const fragment = link[1];
    if (!isPlainFragment(fragment)) continue;
    if (!headingIds.has(fragment)) {
      violations.push(
        `${relativeFile}: plain in-page link #${fragment} has no matching heading id`
      );
    }
  }
}

test("exported resource and reveal pages have heading ids and valid plain #x anchors", (t) => {
  if (!fs.existsSync(outDir)) {
    t.diagnostic(
      "apps/portal/out not built yet — run GITHUB_PAGES=true npm --prefix apps/portal run build " +
        "and re-run npm --prefix apps/portal run test to exercise the exported HTML."
    );
    return;
  }

  const files = [
    ...walkIndexHtml(path.join(outDir, "resources")),
    ...walkIndexHtml(path.join(outDir, "reveal")),
  ].sort();

  assert.ok(files.length > 0, `no resource or reveal pages found under ${outDir}`);

  const violations = [];
  for (const file of files) {
    const relative = path.relative(outDir, file).split(path.sep).join("/");
    checkPageAnchors(relative, fs.readFileSync(file, "utf-8"), violations);
  }
  assert.deepEqual(violations, []);
});

test("anchor checker catches missing heading ids, broken plain links, and skips emoji links", () => {
  const valid = [
    '<article class="prose prose-slate max-w-[70ch]">',
    '<h2 id="overview">Overview<a class="heading-anchor" href="#overview">#</a></h2>',
    '<p><a href="#overview">Jump</a> and <a href="#-emoji-heading">Emoji</a> and <a href="#%EF%B8%8F-emoji">VS16</a></p>',
    "</article>",
  ].join("");
  const clean = [];
  checkPageAnchors("resources/study-plans/valid/index.html", valid, clean);
  assert.deepEqual(clean, []);

  const broken = [
    '<article class="prose max-w-[70ch]">',
    "<h2>No Id</h2>",
    '<h2 id="ok">Ok</h2>',
    '<p><a href="#missing-section">Broken</a></p>',
    "</article>",
  ].join("");
  const found = [];
  checkPageAnchors("resources/study-plans/broken/index.html", broken, found);
  assert.deepEqual(found, [
    "resources/study-plans/broken/index.html: <h2> missing id",
    "resources/study-plans/broken/index.html: plain in-page link #missing-section has no matching heading id",
  ]);
});

import "./require-export.mjs";
