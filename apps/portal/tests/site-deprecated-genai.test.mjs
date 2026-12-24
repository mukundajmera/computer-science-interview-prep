import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test from "node:test";
import { fileURLToPath } from "node:url";
import "./require-export.mjs";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const repoRoot = path.resolve(portalRoot, "..", "..");
const outDir = path.join(portalRoot, "out");

const DEPRECATED_SLUGS = [
  "llm-evaluation-safety-platform",
  "llm-safety-eval-platform",
];
const SUCCESSOR_SLUG = "llm-eval-benchmark-platform";

test("deprecated GenAI HLD folders still start with a Deprecated heading", () => {
  for (const slug of DEPRECATED_SLUGS) {
    const readme = path.join(
      repoRoot,
      "06-genai-systems/02-llm-hld-projects",
      slug,
      "README.md"
    );
    const firstLine =
      fs
        .readFileSync(readme, "utf-8")
        .split(/\r?\n/)
        .find((line) => line.trim().length > 0) ?? "";
    assert.match(firstLine.trim(), /^#\s+(?:⚠️\s*)?Deprecated\b/i, slug);
  }
});

test("registry skips deprecated GenAI HLD folders and route emits noindex pointer pages", () => {
  const registrySource = fs.readFileSync(
    path.join(portalRoot, "src/content/registry.ts"),
    "utf-8"
  );
  assert.match(registrySource, /isDeprecatedReadme\(`\$\{base\}\/README\.md`\)/);

  const pageSource = fs.readFileSync(
    path.join(portalRoot, "src/app/genai/hld/[project]/page.tsx"),
    "utf-8"
  );
  for (const slug of DEPRECATED_SLUGS) {
    assert.ok(pageSource.includes(slug), `pointer route includes ${slug}`);
  }
  assert.ok(
    pageSource.includes(`/genai/hld/${SUCCESSOR_SLUG}`),
    "pointer route links to successor"
  );
  assert.match(pageSource, /robots:\s*\{\s*index:\s*false,\s*follow:\s*true\s*\}/);
});

test("export: /genai/ omits deprecated projects, sitemap omits them, and old URLs serve pointer pages", (t) => {
  if (!fs.existsSync(path.join(outDir, "index.html"))) {
    return t.skip("apps/portal/out is not built yet");
  }

  const genaiHtml = fs.readFileSync(path.join(outDir, "genai/index.html"), "utf-8");
  const genaiHldHtml = fs.readFileSync(
    path.join(outDir, "genai/hld/index.html"),
    "utf-8"
  );
  const sitemapXml = fs.readFileSync(path.join(outDir, "sitemap.xml"), "utf-8");

  for (const slug of DEPRECATED_SLUGS) {
    assert.ok(
      !genaiHtml.includes(`/genai/hld/${slug}`),
      `/genai/ must not list ${slug}`
    );
    assert.ok(
      !genaiHldHtml.includes(`/genai/hld/${slug}`),
      `/genai/hld/ must not list ${slug}`
    );
    assert.ok(
      !sitemapXml.includes(`/genai/hld/${slug}`),
      `sitemap.xml must not list ${slug}`
    );

    const pointerHtml = fs.readFileSync(
      path.join(outDir, "genai/hld", slug, "index.html"),
      "utf-8"
    );
    assert.match(
      pointerHtml,
      /<meta name="robots"[^>]*content="noindex,\s*follow"/i,
      `${slug} is noindex, follow`
    );
    assert.ok(
      pointerHtml.includes(`/genai/hld/${SUCCESSOR_SLUG}`),
      `${slug} links to ${SUCCESSOR_SLUG}`
    );
  }
});
