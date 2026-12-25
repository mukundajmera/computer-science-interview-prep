import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

const portalRoot = fileURLToPath(new URL("..", import.meta.url));
const repoRoot = path.resolve(portalRoot, "../..");

const EXPECTED_GUIDES = [
  {
    slug: "how-to-approach",
    href: "/guides/how-to-approach",
    markdownFile: "02-lld-projects/HOW-TO-APPROACH.md",
    sectionHref: "/lld",
    hubPage: "src/app/lld/page.tsx",
  },
  {
    slug: "interview-qa",
    href: "/guides/interview-qa",
    markdownFile: "02-lld-projects/INTERVIEW-QA.md",
    sectionHref: "/lld",
    hubPage: "src/app/lld/page.tsx",
  },
  {
    slug: "technology-selection",
    href: "/guides/technology-selection",
    markdownFile: "03-hld-concepts/TECHNOLOGY-SELECTION.md",
    sectionHref: "/hld-concepts",
    hubPage: "src/app/hld-concepts/page.tsx",
  },
  {
    slug: "design-template",
    href: "/guides/design-template",
    markdownFile: "04-hld-projects/DESIGN-TEMPLATE.md",
    sectionHref: "/hld",
    hubPage: "src/app/hld/page.tsx",
  },
  {
    slug: "genai-sd-framework",
    href: "/guides/genai-sd-framework",
    markdownFile: "06-genai-systems/GENAI-SD-FRAMEWORK.md",
    sectionHref: "/genai",
    hubPage: "src/app/genai/page.tsx",
  },
  {
    slug: "classic-vs-genai",
    href: "/guides/classic-vs-genai",
    markdownFile: "06-genai-systems/CLASSIC-VS-GENAI.md",
    sectionHref: "/genai",
    hubPage: "src/app/genai/page.tsx",
  },
  {
    slug: "pitfalls",
    href: "/guides/pitfalls",
    markdownFile: "06-genai-systems/PITFALLS.md",
    sectionHref: "/genai",
    hubPage: "src/app/genai/page.tsx",
  },
];

function readPortalFile(relativePath) {
  return fs.readFileSync(path.join(portalRoot, relativePath), "utf-8");
}

async function importRouteManifest() {
  const outputRoot = fs.mkdtempSync(path.join(os.tmpdir(), "portal-guides-manifest-"));
  const transpile = (inputRelativePath, outputName, replacements = []) => {
    const source = readPortalFile(inputRelativePath);
    const transpiled = ts.transpileModule(source, {
      compilerOptions: {
        esModuleInterop: true,
        module: ts.ModuleKind.ES2022,
        target: ts.ScriptTarget.ES2022,
      },
    });
    let outputSource = transpiled.outputText;
    for (const [pattern, replacement] of replacements) {
      outputSource = outputSource.replace(pattern, replacement);
    }
    fs.writeFileSync(path.join(outputRoot, outputName), outputSource);
  };

  transpile("src/lib/sections.ts", "sections.mjs");
  transpile("src/lib/slug-title.ts", "slug-title.mjs");
  transpile("src/content/resource-policy.ts", "resource-policy.mjs", [
    [/from ["']@\/lib\/slug-title["']/g, 'from "./slug-title.mjs"'],
  ]);
  fs.writeFileSync(
    path.join(outputRoot, "registry.mjs"),
    "export function listCodingPackPages() { return []; }\nexport function listProblemBankTopics() { return []; }\nexport function listProblemBankProblems() { return []; }\n"
  );
  transpile("src/content/route-manifest.ts", "route-manifest.mjs", [
    [/from ["']@\/lib\/sections["']/g, 'from "./sections.mjs"'],
    [/from ["']@\/lib\/slug-title["']/g, 'from "./slug-title.mjs"'],
    [/from ["']@\/content\/resource-policy["']/g, 'from "./resource-policy.mjs"'],
    [/from ["']@\/content\/registry["']/g, 'from "./registry.mjs"'],
  ]);

  return import(pathToFileURL(path.join(outputRoot, "route-manifest.mjs")).href);
}

test("all listed guide markdown files exist in the repository", () => {
  for (const guide of EXPECTED_GUIDES) {
    const fullPath = path.join(repoRoot, guide.markdownFile);
    assert.equal(fs.existsSync(fullPath), true, `Missing guide file: ${guide.markdownFile}`);
  }
});

test("route-manifest pins PORTAL_GUIDES, PUBLIC_ROUTE_ROOTS, and /guides routes", async () => {
  const source = readPortalFile("src/content/route-manifest.ts");
  assert.match(source, /"guides"/, "PUBLIC_ROUTE_ROOTS must include guides");

  const { PORTAL_GUIDES, createRouteManifest, getPortalGuide, listGuidesForSection } =
    await importRouteManifest();

  assert.deepEqual(
    PORTAL_GUIDES.map((guide) => ({
      slug: guide.slug,
      href: guide.href,
      markdownFile: guide.markdownFile,
      sectionHref: guide.sectionHref,
    })),
    EXPECTED_GUIDES.map(({ slug, href, markdownFile, sectionHref }) => ({
      slug,
      href,
      markdownFile,
      sectionHref,
    }))
  );

  for (const guide of EXPECTED_GUIDES) {
    assert.equal(getPortalGuide(guide.slug)?.href, guide.href);
  }
  assert.equal(listGuidesForSection("/lld").length, 2);
  assert.equal(listGuidesForSection("/hld-concepts").length, 1);
  assert.equal(listGuidesForSection("/hld").length, 1);
  assert.equal(listGuidesForSection("/genai").length, 3);

  const manifest = createRouteManifest({
    registry: {
      theory: [],
      patterns: [],
      lldProjects: [],
      hldConcepts: [],
      hldProjects: [],
      genaiConcepts: [],
      genaiLLD: [],
      genaiHLD: [],
      codingTopics: [],
      caseStudies: [],
    },
    quizSlugs: [],
    interviewProblems: [],
  });

  const hrefs = new Set(manifest.routes.map((route) => route.href));
  assert.equal(hrefs.has("/guides"), true);
  for (const guide of EXPECTED_GUIDES) {
    assert.equal(hrefs.has(guide.href), true, `Route manifest missing ${guide.href}`);
  }
});

test("resource-links pins guides in PORTAL_ROUTE_ROOTS and maps guide files to /guides/<slug>", () => {
  const source = readPortalFile("src/content/resource-links.ts");
  assert.match(source, /"guides"/, "PORTAL_ROUTE_ROOTS must include guides");
  for (const guide of EXPECTED_GUIDES) {
    assert.ok(
      source.includes(guide.markdownFile.replace(/\.md$/, "")),
      `resource-links.ts missing ${guide.markdownFile}`
    );
    assert.ok(
      source.includes(guide.href),
      `resource-links.ts missing ${guide.href}`
    );
  }
});

test("guides index, guide detail route, and four section hubs wire the Guides contract", () => {
  const indexSource = readPortalFile("src/app/guides/page.tsx");
  assert.match(indexSource, /PORTAL_GUIDES/);
  assert.match(indexSource, /PageHeader/);
  assert.match(indexSource, /ContentList/);

  const detailSource = readPortalFile("src/app/guides/[guide]/page.tsx");
  assert.match(detailSource, /generateStaticParams/);
  assert.match(detailSource, /generateMetadata/);
  assert.match(detailSource, /getPortalGuide/);
  assert.match(detailSource, /PageHeader/);
  assert.match(detailSource, /MarkdownRenderer/);
  assert.match(detailSource, /buildArticleOutline/);

  const hubPages = [
    ["src/app/lld/page.tsx", "/lld"],
    ["src/app/hld/page.tsx", "/hld"],
    ["src/app/hld-concepts/page.tsx", "/hld-concepts"],
    ["src/app/genai/page.tsx", "/genai"],
  ];

  for (const [hubPath, sectionHref] of hubPages) {
    const hubSource = readPortalFile(hubPath);
    assert.ok(
      hubSource.includes(`listGuidesForSection("${sectionHref}")`),
      `${hubPath} must call listGuidesForSection("${sectionHref}")`
    );
    assert.match(hubSource, /title="Guides"/, `${hubPath} must render a Guides section`);
  }
});
