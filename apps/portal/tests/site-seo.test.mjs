import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";

const portalRoot = fileURLToPath(new URL("..", import.meta.url));
const outDir = path.join(portalRoot, "out");
const hasExport = fs.existsSync(path.join(outDir, "index.html"));

const siteConfig = await import(
  pathToFileURL(path.join(portalRoot, "site-config.mjs")).href
);
const exportChecker = await import(
  pathToFileURL(path.join(portalRoot, "scripts", "check-static-export.mjs"))
    .href
);

const {
  buildMetaDescription,
  DEFAULT_GITHUB_PAGES_BASE_PATH,
  DEFAULT_SITE_URL,
  MAX_DESCRIPTION_LENGTH,
  publicFileUrl,
  publicPageUrl,
  resolveSiteUrl,
} = siteConfig;

function readSource(relativePath) {
  return fs.readFileSync(path.join(portalRoot, relativePath), "utf-8");
}

// Every route that renders ContentArticlePage; each one supplies its own
// metadata through generateMetadata.
const ARTICLE_ROUTES = [
  "src/app/theory/[topicArea]/[article]/page.tsx",
  "src/app/patterns/[category]/[pattern]/page.tsx",
  "src/app/coding/[topic]/page.tsx",
  "src/app/lld/[project]/page.tsx",
  "src/app/hld-concepts/[concept]/page.tsx",
  "src/app/hld/[project]/page.tsx",
  "src/app/genai/concepts/[concept]/page.tsx",
  "src/app/genai/lld/[project]/page.tsx",
  "src/app/genai/hld/[project]/page.tsx",
  "src/app/case-studies/[study]/page.tsx",
];

function listIndexFiles(dir) {
  if (!fs.existsSync(dir)) return [];

  return fs.readdirSync(dir, { withFileTypes: true }).flatMap((entry) => {
    const fullPath = path.join(dir, entry.name);
    if (entry.isDirectory()) return listIndexFiles(fullPath);
    return entry.isFile() && entry.name === "index.html" ? [fullPath] : [];
  });
}

function tagsOf(html, tagName) {
  const pattern = new RegExp(`<${tagName}\\b[^>]*>`, "gi");
  return html.match(pattern) ?? [];
}

function tagsWithAttribute(html, tagName, attributeName, value) {
  return tagsOf(html, tagName).filter((tag) => {
    const quoted = new RegExp(
      `${attributeName}\\s*=\\s*["']?${value}(?:["']|\\s|/|>)`,
      "i"
    );
    return quoted.test(tag);
  });
}

function routePathOf(indexFile) {
  const relative = path
    .relative(outDir, path.dirname(indexFile))
    .split(path.sep)
    .join("/");
  return relative ? `/${relative}` : "/";
}

function stripBasePath(pathname) {
  const prefix = DEFAULT_GITHUB_PAGES_BASE_PATH;
  if (pathname === "/" || pathname === `${prefix}/`) return "/";

  const withoutPrefix = pathname.startsWith(prefix)
    ? pathname.slice(prefix.length)
    : pathname;
  return withoutPrefix.replace(/\/+$/, "") || "/";
}

function sitemapLocations() {
  const xml = fs.readFileSync(path.join(outDir, "sitemap.xml"), "utf-8");
  return [...xml.matchAll(/<loc>\s*([^<\s]+)\s*<\/loc>/g)].map((m) => m[1]);
}

// --- site-config: the one SITE_URL value -----------------------------------

test("SITE_URL defaults to the GitHub Pages URL", () => {
  assert.equal(DEFAULT_SITE_URL, "https://mukundajmera.github.io/computer-science-interview-prep");
  assert.equal(resolveSiteUrl({}), DEFAULT_SITE_URL);
  assert.equal(
    resolveSiteUrl({ GITHUB_PAGES: "true" }),
    DEFAULT_SITE_URL,
    "the Pages build uses the default URL"
  );
});

test("SITE_URL overrides the default verbatim", () => {
  assert.equal(
    resolveSiteUrl({ SITE_URL: "https://design.dev" }),
    "https://design.dev"
  );
  assert.equal(
    resolveSiteUrl({ SITE_URL: "  https://design.dev/my/portal/  " }),
    "https://design.dev/my/portal",
    "surrounding space and trailing slashes are trimmed"
  );
  assert.equal(
    resolveSiteUrl({ SITE_URL: "" }),
    DEFAULT_SITE_URL,
    "an empty override is treated as unset"
  );
});

test("the default site URL follows the GitHub Pages base path", () => {
  assert.equal(
    resolveSiteUrl({ GITHUB_PAGES_BASE_PATH: "" }),
    "https://mukundajmera.github.io",
    "a root-path build publishes at the domain root"
  );
  assert.equal(
    resolveSiteUrl({ GITHUB_PAGES_BASE_PATH: "/custom-portal/" }),
    "https://mukundajmera.github.io/custom-portal"
  );
  assert.equal(
    resolveSiteUrl({ SITE_URL: "https://design.dev", GITHUB_PAGES_BASE_PATH: "" }),
    "https://design.dev",
    "an explicit SITE_URL wins over the base path"
  );
});

test("a scheme-less SITE_URL fails fast", () => {
  assert.throws(
    () => resolveSiteUrl({ SITE_URL: "design.dev" }),
    /Invalid SITE_URL/
  );
});

test("page and file URLs are built from the site URL", () => {
  const base = "https://design.dev/portal";

  assert.equal(publicPageUrl("/", base), "https://design.dev/portal/");
  assert.equal(
    publicPageUrl("/theory/locking/deadlock-avoidance", base),
    "https://design.dev/portal/theory/locking/deadlock-avoidance/",
    "page URLs match trailingSlash: true"
  );
  assert.equal(
    publicPageUrl("/hld/url-shortener/", base),
    "https://design.dev/portal/hld/url-shortener/",
    "a trailing slash is not doubled"
  );
  assert.equal(
    publicPageUrl("patterns", base),
    "https://design.dev/portal/patterns/",
    "a missing leading slash is added"
  );
  assert.equal(
    publicFileUrl("sitemap.xml", base),
    "https://design.dev/portal/sitemap.xml",
    "exported files keep their extension and gain no slash"
  );
  assert.equal(
    publicFileUrl("/robots.txt", base),
    "https://design.dev/portal/robots.txt"
  );
});

// --- site-config: metadata description -------------------------------------

test("buildMetaDescription returns the first sentence of the page", () => {
  assert.equal(
    buildMetaDescription("<h1>Parking Lot</h1><p>Design a lot. It has floors.</p>"),
    "Parking Lot Design a lot."
  );
  assert.equal(
    buildMetaDescription("<p>Design &amp; build a cache.</p>"),
    "Design & build a cache.",
    "entities are decoded"
  );
  assert.equal(
    buildMetaDescription("<pre>for (i = 0; i &lt; n; i++) {}</pre><p>Two stacks.</p>"),
    "Two stacks.",
    "code blocks are skipped"
  );
  assert.equal(buildMetaDescription(""), "");
  assert.equal(buildMetaDescription(undefined), "");
  assert.equal(buildMetaDescription("<p>Plain text with no terminator</p>"), "Plain text with no terminator");
});

test("buildMetaDescription stays within the 160 character budget", () => {
  const long = `<p>${"word ".repeat(60)}tail.</p>`;
  const description = buildMetaDescription(long);

  assert.equal(MAX_DESCRIPTION_LENGTH, 160);
  assert.ok(
    description.length <= MAX_DESCRIPTION_LENGTH,
    `description is ${description.length} characters`
  );
  assert.ok(description.endsWith("…"), "truncation is marked with an ellipsis");
  assert.ok(!description.endsWith(" …"), "no space before the ellipsis");
});

// --- source contracts ------------------------------------------------------

test("sitemap.ts excludes reveal, draft and coming-soon route entries", () => {
  const source = readSource("src/app/sitemap.ts");

  assert.match(source, /import type \{ MetadataRoute \} from "next"/);
  assert.match(source, /export default function sitemap\(\): MetadataRoute\.Sitemap/);
  assert.match(source, /createRouteManifest/);
  assert.match(source, /buildRegistry\(\)/);
  assert.match(source, /listQuizSlugs\(\)/);
  assert.match(source, /listResourceEntries\(\)/);
  assert.match(source, /listInterviewProblems\(\)/);
  assert.match(source, /getDraftHrefs\(\)/);
  assert.match(source, /route\.source !== "reveal"/);
  assert.match(source, /!draftHrefs\.has\(route\.href\)/);
  assert.match(source, /route\.status !== "coming-soon"/);
  assert.match(source, /publicPageUrl\(route\.href, siteUrl\)/);
  assert.match(source, /resolveSiteUrl\(\)/);
  assert.doesNotMatch(source, /mukundajmera|github\.io|localhost/, "no hard-coded host");
});

test("robots.ts points crawlers at the sitemap for the same site URL", () => {
  const source = readSource("src/app/robots.ts");

  assert.match(source, /import type \{ MetadataRoute \} from "next"/);
  assert.match(source, /export default function robots\(\): MetadataRoute\.Robots/);
  assert.match(source, /userAgent: "\*"/);
  assert.match(source, /allow: "\/"/);
  assert.match(source, /sitemap: publicFileUrl\("sitemap\.xml", siteUrl\)/);
  assert.match(source, /resolveSiteUrl\(\)/);
  assert.doesNotMatch(source, /disallow/i, "the sitemap must not list blocked URLs");
  assert.doesNotMatch(source, /mukundajmera|github\.io|localhost/);
});

test("root layout sets the shared metadata defaults from the site URL", () => {
  const source = readSource("src/app/layout.tsx");

  assert.match(source, /metadataBase: new URL\(siteUrl\)/);
  assert.match(source, /const siteUrl = `\$\{resolveSiteUrl\(\)\}\/`/);
  assert.match(source, /title: SITE_TITLE/);
  assert.match(source, /description: SITE_DESCRIPTION/);
  assert.match(source, /openGraph: \{/);
  assert.match(source, /siteName: SITE_TITLE/);
  assert.match(source, /twitter: \{ card: "summary_large_image", images: \[socialImageUrl\(\)\] \}/);
  assert.match(source, /robots: \{ index: true, follow: true \}/);
  assert.doesNotMatch(
    source,
    /alternates:\s*\{[^}]*canonical/,
    "a layout-level canonical is constant and would point every page at one URL"
  );
  assert.doesNotMatch(source, /<link rel="canonical"/);
  assert.doesNotMatch(source, /title: \{[^}]*template/, "pages already carry the brand in their titles");
  assert.doesNotMatch(source, /mukundajmera|github\.io|localhost/);
});

test("main entry pages use page metadata and share the app Open Graph image", () => {
  for (const [route, href] of [
    ["src/app/page.tsx", "/"],
    ["src/app/start/page.tsx", "/start"],
    ["src/app/learning-paths/page.tsx", "/learning-paths"],
    ["src/app/flashcards/page.tsx", "/flashcards"],
  ]) {
    const source = readSource(route);
    assert.match(source, /import \{ pageMetadata \} from "@\/lib\/page-metadata"/, route);
    assert.ok(source.includes(`pageMetadata("${href}"`), `${route} has its canonical href`);
  }
});

test("start-here redirects to the canonical start page and opts out of indexing", () => {
  const source = readSource("src/app/start-here/page.tsx");
  assert.match(source, /pageMetadata\(\s*"\/start"/);
  assert.match(source, /\{ index: false \}/);
});

test("the article shell renders no head tags of its own", () => {
  const source = readSource("src/components/content/ContentArticlePage.tsx");

  assert.doesNotMatch(source, /ArticleMetadata/);
  assert.doesNotMatch(source, /<meta\b/, "head tags come from generateMetadata");
  assert.doesNotMatch(source, /<link\b/);
  assert.doesNotMatch(source, /<title\b/);
  assert.doesNotMatch(
    source,
    /buildMetaDescription|publicPageUrl|resolveSiteUrl|site-config/,
    "the shell no longer computes metadata, so it must not import the config"
  );
  assert.match(source, /buildRegistry/);
  assert.match(source, /getDraftHrefs/);
  assert.match(source, /searchable = true/);
});

test("article metadata goes through the Next.js metadata API", () => {
  const source = readSource("src/lib/article-metadata.ts");

  assert.match(source, /import type \{ Metadata \} from "next"/);
  assert.match(source, /function buildArticleMetadata/);
  assert.match(source, /: Metadata \{/);
  assert.match(source, /title,/);
  assert.match(source, /description: summary/);
  assert.match(source, /alternates: \{ canonical \}/);
  assert.match(source, /openGraph: \{/);
  assert.match(source, /type: "article"/);
  assert.match(source, /url: canonical/);
  assert.match(source, /twitter: \{/);
  assert.match(source, /robots\?: Metadata\["robots"\]/);
  assert.match(source, /href\.startsWith\("\/reveal\/"\)/);
  assert.match(source, /item\?\.status === "coming-soon"/);
  assert.match(source, /index: false, follow: true/);
  assert.match(
    source,
    /publicPageUrl\(href, resolveSiteUrl\(\)\)/,
    "the canonical is the same URL the sitemap builds from the registry href"
  );
  assert.match(source, /function articleDescriptionFromMarkdown/);
  assert.match(source, /loadFile\(markdownFile\)/);
  assert.match(source, /renderPortalMarkdown\(raw, markdownFile, currentRoute\)/);
  assert.match(source, /buildMetaDescription\(html\)/);
  assert.match(
    source,
    /isBlockedBySourceProvenance\(markdownFile\)/,
    "blocked sources yield no description instead of throwing"
  );
  assert.doesNotMatch(source, /<meta\b|<link\b/, "no hand-rendered head tags");
  assert.doesNotMatch(source, /mukundajmera|github\.io|localhost/);
});

test("reveal routes explicitly opt out of indexing", () => {
  for (const route of [
    "src/app/reveal/quiz-answer/[quiz]/page.tsx",
    "src/app/reveal/solution/[type]/[slug]/page.tsx",
  ]) {
    const source = readSource(route);
    assert.match(source, /\{ index: false, follow: true \}/, route);
  }
});

test("every article route exports generateMetadata for its registry item", () => {
  for (const route of ARTICLE_ROUTES) {
    const source = readSource(route);

    assert.match(source, /from "@\/lib\/article-metadata"/, route);
    assert.match(
      source,
      /export async function generateMetadata\(\{ params \}: Props\): Promise<Metadata>/,
      `${route} must type its metadata args like its page`
    );

    // metadata API only: rendering tags here would duplicate the layout's
    assert.doesNotMatch(source, /<meta\b|<link rel="canonical"/, route);

    // one lookup shared by the page and its metadata, so they cannot drift
    const finder = source.match(/function (find[A-Za-z]+)\(/)?.[1];
    assert.ok(finder, `${route} has no named registry lookup`);
    assert.equal(
      (source.match(new RegExp(`${finder}\\(params\\)`, "g")) ?? []).length,
      2,
      `${route} must call the lookup once from the page and once from generateMetadata`
    );

    assert.match(source, /if \(!\w+\) return \{\};/, `${route} metadata guard`);
    assert.match(source, /buildArticleMetadata\(\{/, route);
    assert.match(source, /href: \w+\.href,/, route);
    assert.match(source, /articleDescriptionFromMarkdown\(/, route);
  }
});

test("the 404 page keeps its UI and stays out of the index", () => {
  const source = readSource("src/app/not-found.tsx");

  assert.match(source, /export default function NotFound\(\)/);
  assert.match(source, /404 - Page not found/);
  assert.match(source, /PORTAL_SECTIONS\.map/);
  assert.match(source, /robots: \{ index: false, follow: true \}/);
  assert.doesNotMatch(source, /["']use client["']/);
});

// --- exported site ---------------------------------------------------------

test("the export contains sitemap.xml and robots.txt", (t) => {
  if (!hasExport) return t.skip("apps/portal/out is not built yet");

  assert.ok(fs.existsSync(path.join(outDir, "sitemap.xml")), "out/sitemap.xml");
  assert.ok(fs.existsSync(path.join(outDir, "robots.txt")), "out/robots.txt");

  const robots = fs.readFileSync(path.join(outDir, "robots.txt"), "utf-8");
  const xml = fs.readFileSync(path.join(outDir, "sitemap.xml"), "utf-8");

  assert.match(robots, /User-agent: \*/i);
  assert.match(robots, /Allow: \//i);
  assert.match(
    robots,
    /Sitemap:\s*https?:\/\/\S+\/sitemap\.xml/i,
    "robots.txt advertises the sitemap of the same site URL"
  );
  assert.match(xml, /<urlset[^>]*sitemap/);
  assert.ok(sitemapLocations().length > 0, "sitemap has at least one URL");
});

test("every sitemap URL maps to an exported file", (t) => {
  if (!hasExport) return t.skip("apps/portal/out is not built yet");

  const locations = sitemapLocations();
  const missing = locations.filter(
    (location) =>
      !exportChecker.existsForUrl(stripBasePath(new URL(location).pathname), outDir)
  );

  assert.deepEqual(missing.slice(0, 20), [], "sitemap URLs without an exported page");
});

test("sitemap URLs and robots.txt share one site URL origin", (t) => {
  if (!hasExport) return t.skip("apps/portal/out is not built yet");

  const locations = sitemapLocations();
  const robots = fs.readFileSync(path.join(outDir, "robots.txt"), "utf-8");
  const robotsSitemap = robots.match(/Sitemap:\s*(\S+)/i)?.[1];

  assert.ok(locations.length > 0, "sitemap has at least one URL");
  assert.ok(robotsSitemap, "robots.txt declares a sitemap");
  assert.match(robotsSitemap, /\/sitemap\.xml$/);
  assert.equal(
    new URL(robotsSitemap).origin,
    new URL(locations[0]).origin,
    "robots.txt and the sitemap agree on the site URL"
  );
  assert.equal(
    new URL(locations[0]).origin,
    new URL(resolveSiteUrl({ SITE_URL: process.env.SITE_URL })).origin,
    "the export used the configured site URL"
  );
  assert.ok(
    locations.every(
      (location) =>
        !/\/{3,}/.test(location) &&
        !location.replace(/^[a-z][a-z0-9+.-]*:\/\//i, "").includes("//")
    ),
    "absolute URLs with a single slash after the host"
  );
});

test("no exported page emits duplicate canonical or description tags", (t) => {
  if (!hasExport) return t.skip("apps/portal/out is not built yet");

  const duplicates = [];

  for (const indexFile of listIndexFiles(outDir)) {
    const html = fs.readFileSync(indexFile, "utf-8");
    const relative = path.relative(outDir, indexFile).split(path.sep).join("/");
    const headEnd = html.indexOf("</head>");
    const head = headEnd === -1 ? html : html.slice(0, headEnd);
    const checks = [
      ["canonical", tagsWithAttribute(html, "link", "rel", "canonical").length],
      ["og:url", tagsWithAttribute(html, "meta", "property", "og:url").length],
      ["og:title", tagsWithAttribute(html, "meta", "property", "og:title").length],
      ["description", tagsWithAttribute(html, "meta", "name", "description").length],
      // head only: an inline svg <title> in the article body is not metadata
      ["title", tagsOf(head, "title").length],
    ];

    for (const [label, count] of checks) {
      if (count > 1) duplicates.push(`${relative}: ${count} ${label} tags`);
    }
  }

  assert.deepEqual(duplicates.slice(0, 20), [], "duplicate head tags");
});

test("article pages carry one canonical, description and og:title each", (t) => {
  if (!hasExport) return t.skip("apps/portal/out is not built yet");

  const locByRoute = new Map(
    sitemapLocations().map((location) => [
      stripBasePath(new URL(location).pathname),
      location,
    ])
  );
  const articleRoots = [
    "theory",
    "patterns",
    "coding",
    "lld",
    "hld-concepts",
    "hld",
    "genai",
    "case-studies",
  ];
  // Sample the deepest pages of every root, which are the article pages; the
  // shallower section landing pages are not covered by an article route.
  const sampled = articleRoots.flatMap((root) =>
    listIndexFiles(path.join(outDir, root))
      .sort((a, b) => b.split(path.sep).length - a.split(path.sep).length)
      .slice(0, 4)
  );
  const failures = [];

  assert.ok(sampled.length > 0, "no article pages found in the export");

  for (const indexFile of sampled) {
    const html = fs.readFileSync(indexFile, "utf-8");
    const route = routePathOf(indexFile);
    const robots = tagsWithAttribute(html, "meta", "name", "robots")[0];
    const canonical = tagsWithAttribute(html, "link", "rel", "canonical");
    const href = canonical[0]?.match(/href=(?:"|')?([^"'\s>]+)/)?.[1] ?? "";

    if (/noindex/i.test(robots ?? "")) {
      if (!/follow/i.test(robots ?? "")) {
        failures.push(`${route}: noindex page is missing follow`);
      }
      if (locByRoute.has(route)) {
        failures.push(`${route}: noindex page remains in the sitemap`);
      }
    } else {
      if (canonical.length !== 1) {
        failures.push(`${route}: ${canonical.length} canonical tags`);
      } else if (href !== locByRoute.get(route)) {
        failures.push(
          `${route}: canonical ${href} is not the sitemap URL ${locByRoute.get(route)}`
        );
      }
    }

    for (const [label, count] of [
      ["description", tagsWithAttribute(html, "meta", "name", "description").length],
      ["og:title", tagsWithAttribute(html, "meta", "property", "og:title").length],
    ]) {
      if (count !== 1) failures.push(`${route}: ${count} ${label} tags`);
    }
  }

  console.info(`site-seo: sampled ${sampled.length} article pages`);
  assert.deepEqual(
    failures.slice(0, 20),
    [],
    "each article page has exactly one canonical equal to its sitemap URL, one description and one og:title"
  );
});

test("the exported 404 page is marked noindex", (t) => {
  if (!hasExport) return t.skip("apps/portal/out is not built yet");

  const candidates = [
    path.join(outDir, "404", "index.html"),
    path.join(outDir, "404.html"),
  ].filter((candidate) => fs.existsSync(candidate));

  if (candidates.length === 0) return t.skip("no exported 404 page");

  for (const candidate of candidates) {
    assert.match(
      fs.readFileSync(candidate, "utf-8"),
      /<meta name="robots"[^>]*content="noindex[^"]*follow/i,
      path.basename(candidate)
    );
  }
});
import "./require-export.mjs";
