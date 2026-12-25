import "./require-export.mjs";
import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");

test("the share image is a 1200x630 PNG in public/", () => {
  const png = fs.readFileSync(path.join(portalRoot, "public/og-image.png"));
  assert.equal(png.subarray(1, 4).toString(), "PNG");
  assert.equal(png.readUInt32BE(16), 1200);
  assert.equal(png.readUInt32BE(20), 630);
});

test("export: home and an article page carry og:image and a large twitter card", (t) => {
  const out = path.join(portalRoot, "out");
  if (!fs.existsSync(out)) return t.diagnostic("apps/portal/out not built; export check skipped.");
  for (const page of ["index.html", "start/index.html", "theory/index.html"]) {
    const html = fs.readFileSync(path.join(out, page), "utf-8");
    assert.match(html, /<meta property="og:image" content="https:\/\/[^"]+\/og-image\.png"/, page);
    assert.match(html, /<meta name="twitter:card" content="summary_large_image"/, page);
  }
  assert.ok(fs.existsSync(path.join(out, "og-image.png")));
});
