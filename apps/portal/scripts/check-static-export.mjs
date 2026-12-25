import fs from "node:fs";
import path from "node:path";
import { fileURLToPath, pathToFileURL } from "node:url";
import {
  DEFAULT_GITHUB_PAGES_BASE_PATH,
  normalizeBasePath,
} from "../site-config.mjs";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const repoRoot = path.resolve(portalRoot, "../..");
const outDir = path.join(portalRoot, "out");
const quizSourceDir = path.join(repoRoot, "quizzes");
const quizAnswersDir = path.join(repoRoot, "quizzes", "answers");
const prerenderManifestPath = path.join(
  portalRoot,
  ".next/prerender-manifest.json"
);
const routesManifestPath = path.join(portalRoot, ".next/routes-manifest.json");
const appPathRoutesManifestPath = path.join(
  portalRoot,
  ".next/app-path-routes-manifest.json"
);
const basePath = normalizeBasePath(
  process.env.BASE_PATH ?? process.env.GITHUB_PAGES_BASE_PATH ?? DEFAULT_GITHUB_PAGES_BASE_PATH
);
/** Inline Next.js flight-data scripts. They repeat page text as JSON strings, so source code shown on a
 *  page (a Java string holding "<a href='x'>") looks like a link there. Real anchors are in the HTML. */
const flightScriptPattern = /<script>self\.__next_f\.push[\s\S]*?<\/script>/g;
const attributeUrlPattern = /\b(?:href|src)=\\?["']([^"'\\]+)\\?["']/g;

const representativePages = [
  "index.html",
  "coding/08-dfs/index.html",
  "coding/sliding-window/index.html",
  "coding/bfs-dfs/index.html",
  "coding/dynamic-programming/index.html",
  "coding/greedy/index.html",
  "coding/backtracking/index.html",
  "coding/heap-priority-queue/index.html",
  "coding/trie/index.html",
  "coding/union-find/index.html",
  "theory/big-data-structures/merkle-tree/index.html",
  "theory/big-data-structures/trie/index.html",
  "hld-concepts/caching/index.html",
  "hld/url-shortener/index.html",
  "genai/lld/embedding-service/index.html",
  "interview/lld/parking-lot/index.html",
  "interview/coding/bfs-dfs-pack/index.html",
  "interview/coding/dynamic-programming-pack/index.html",
  "interview/coding/greedy-pack/index.html",
  "interview/coding/backtracking-pack/index.html",
  "interview/coding/heap-priority-queue-pack/index.html",
  "interview/coding/trie-pack/index.html",
  "interview/coding/union-find-pack/index.html",
  "reveal/solution/lld/parking-lot/index.html",
  "reveal/solution/coding/bfs-dfs-pack/index.html",
  "reveal/solution/coding/dynamic-programming-pack/index.html",
  "reveal/solution/coding/greedy-pack/index.html",
  "reveal/solution/coding/backtracking-pack/index.html",
  "reveal/solution/coding/heap-priority-queue-pack/index.html",
  "reveal/solution/coding/trie-pack/index.html",
  "reveal/solution/coding/union-find-pack/index.html",
  "quizzes/design-patterns/index.html",
  "quizzes/sliding-window/index.html",
  "quizzes/bfs-dfs/index.html",
  "quizzes/dynamic-programming/index.html",
  "quizzes/greedy/index.html",
  "quizzes/backtracking/index.html",
  "quizzes/heap-priority-queue/index.html",
  "quizzes/trie/index.html",
  "quizzes/union-find/index.html",
  "reveal/quiz-answer/design-patterns/index.html",
  "reveal/quiz-answer/sliding-window/index.html",
  "reveal/quiz-answer/bfs-dfs/index.html",
  "reveal/quiz-answer/dynamic-programming/index.html",
  "reveal/quiz-answer/greedy/index.html",
  "reveal/quiz-answer/backtracking/index.html",
  "reveal/quiz-answer/heap-priority-queue/index.html",
  "reveal/quiz-answer/trie/index.html",
  "reveal/quiz-answer/union-find/index.html",
  "resources/study-plans/1-week-plan/index.html",
];

function walkIndexFiles(dir) {
  return fs.readdirSync(dir, { withFileTypes: true }).flatMap((entry) => {
    const fullPath = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      if (entry.name === "pagefind") return [];
      return walkIndexFiles(fullPath);
    }
    return entry.isFile() && entry.name === "index.html" ? [fullPath] : [];
  });
}

function listRoutePaths(prefix, rootDir = outDir) {
  const root = path.join(rootDir, prefix);
  if (!fs.existsSync(root)) return [];

  return walkIndexFiles(root)
    .map((filePath) => {
      const relativeFile = path.relative(rootDir, filePath).split(path.sep).join("/");
      return `/${relativeFile.replace(/\/index\.html$/, "")}`;
    })
    .filter((route) => route !== `/${prefix}`);
}

export function listQuizAnswerSourceSlugs(rootDir = quizAnswersDir) {
  if (!fs.existsSync(rootDir)) return [];

  return fs
    .readdirSync(rootDir, { withFileTypes: true })
    .filter((entry) => entry.isFile() && entry.name.endsWith("-answers.md"))
    .map((entry) => entry.name.replace(/-answers\.md$/, ""))
    .sort((a, b) => a.localeCompare(b));
}

export function listQuizSourceSlugs(rootDir = quizSourceDir) {
  if (!fs.existsSync(rootDir)) return [];

  return fs
    .readdirSync(rootDir, { withFileTypes: true })
    .filter((entry) => entry.isFile() && entry.name.endsWith("-quiz.md"))
    .map((entry) => entry.name.replace(/-quiz\.md$/, ""))
    .sort((a, b) => a.localeCompare(b));
}

function assertExists(relativePath) {
  const fullPath = path.join(outDir, relativePath);
  if (!fs.existsSync(fullPath)) {
    throw new Error(`Missing static export artifact: ${relativePath}`);
  }
}

function isFile(filePath) {
  try {
    return fs.statSync(filePath).isFile();
  } catch {
    return false;
  }
}

export function existsForUrl(urlPath, rootDir = outDir) {
  const cleanPath = urlPath.replace(/^\/+/, "").replace(/\/$/, "");
  const candidates = [cleanPath];

  try {
    const decodedPath = decodeURIComponent(cleanPath);
    if (decodedPath !== cleanPath) candidates.push(decodedPath);
  } catch {
    // Keep checking the raw URL path; malformed escapes should fail naturally.
  }

  return candidates.some((candidate) => {
    const filePath = path.resolve(rootDir, candidate);
    const relativeToOut = path.relative(rootDir, filePath);
    if (relativeToOut.startsWith("..") || path.isAbsolute(relativeToOut)) {
      return false;
    }

    return (
      isFile(filePath) ||
      isFile(`${filePath}.html`) ||
      isFile(path.join(filePath, "index.html"))
    );
  });
}

function normalizeHref(filePath, href, rootDir = outDir) {
  const withoutFragment = href.split(/[?#]/)[0];
  if (!withoutFragment) return null;

  if (
    withoutFragment === basePath ||
    withoutFragment.startsWith(`${basePath}/`)
  ) {
    return withoutFragment.slice(basePath.length) || "/";
  }

  if (withoutFragment.startsWith("/")) return withoutFragment;

  const absolutePath = path.resolve(path.dirname(filePath), withoutFragment);
  return `/${path.relative(rootDir, absolutePath).split(path.sep).join("/")}`;
}

export function validateInternalLinks(rootDir = outDir) {
  const failures = [];
  const basePathFailures = [];

  for (const filePath of walkIndexFiles(rootDir)) {
    const relativeFile = path.relative(rootDir, filePath).split(path.sep).join("/");
    if (relativeFile.startsWith("404/") || relativeFile.startsWith("pagefind/")) continue;

    const html = fs.readFileSync(filePath, "utf-8").replace(flightScriptPattern, "");
    for (const match of html.matchAll(attributeUrlPattern)) {
      const href = match[1];
      if (/^(?:[a-z][a-z0-9+.-]*:|\/\/|#)/i.test(href)) continue;
      if (
        basePath &&
        href.startsWith("/") &&
        href !== basePath &&
        !href.startsWith(`${basePath}/`)
      ) {
        basePathFailures.push(`${relativeFile} -> ${href}`);
      }

      const normalized = normalizeHref(filePath, href, rootDir);
      if (!normalized) continue;
      if (!existsForUrl(normalized, rootDir)) {
        failures.push(`${relativeFile} -> ${href} -> ${normalized}`);
      }
    }
  }

  if (failures.length > 0) {
    throw new Error(
      `Broken static export links:\n${failures.slice(0, 120).join("\n")}`
    );
  }

  if (basePathFailures.length > 0) {
    throw new Error(
      `Root-relative links are not GitHub Pages basePath safe:\n${basePathFailures
        .slice(0, 120)
        .join("\n")}`
    );
  }
}

// Largest per-route JavaScript payload measured on the 2026-11-28 build:
// 460,186 bytes (progress/index.html, 777 routes scanned). Budget is that
// baseline plus 15 percent, rounded up to the next 1,000 bytes. SITE-10
// re-baselines this after the theme, reading-layout and search work lands.
export const PER_ROUTE_JS_BUDGET_BYTES = 530000;

const nextAssetPrefix = "/_next/";
const pagefindAssetPrefix = "/pagefind/";

function isPagefindUrl(url) {
  const withoutQuery = url.split(/[?#]/)[0];
  return withoutQuery.includes(pagefindAssetPrefix);
}

function isNextJavaScriptUrl(url) {
  const withoutQuery = url.split(/[?#]/)[0];
  if (isPagefindUrl(withoutQuery)) return false;
  return withoutQuery.includes(nextAssetPrefix) && withoutQuery.endsWith(".js");
}

// Sums the bytes of every distinct Next chunk a route's HTML references.
// This is the route's first-load JavaScript for the static export: every
// chunk the page pulls in before it can render. Returned per route so the
// budget and the baseline checks share one measurement.
export function measureRouteJs(rootDir = outDir) {
  const routeBytes = new Map();

  for (const filePath of walkIndexFiles(rootDir)) {
    const relativeFile = path.relative(rootDir, filePath).split(path.sep).join("/");
    if (relativeFile.startsWith("404/") || relativeFile.startsWith("pagefind/")) continue;

    const html = fs.readFileSync(filePath, "utf-8");
    const seenChunks = new Set();
    let totalBytes = 0;

    for (const match of html.matchAll(attributeUrlPattern)) {
      const url = match[1];
      if (!isNextJavaScriptUrl(url)) continue;

      const normalized = normalizeHref(filePath, url, rootDir);
      if (!normalized || seenChunks.has(normalized)) continue;
      seenChunks.add(normalized);

      const chunkPath = path.resolve(rootDir, normalized.replace(/^\/+/, ""));
      if (isFile(chunkPath)) {
        totalBytes += fs.statSync(chunkPath).size;
      }
      // A missing chunk is already reported by validateInternalLinks.
    }

    routeBytes.set(relativeFile, totalBytes);
  }

  return routeBytes;
}

// Fails when any route exceeds the absolute budget. Reported per route so
// the owner sees exactly which page got heavier.
export function validateJsBudget(
  rootDir = outDir,
  budgetBytes = PER_ROUTE_JS_BUDGET_BYTES
) {
  const failures = [];

  for (const [relativeFile, totalBytes] of measureRouteJs(rootDir)) {
    if (totalBytes > budgetBytes) {
      failures.push(
        `${relativeFile}: ${totalBytes} bytes of JavaScript exceeds the ${budgetBytes} byte budget`
      );
    }
  }

  if (failures.length > 0) {
    throw new Error(
      `Per-route JavaScript size budget exceeded:\n${failures
        .slice(0, 120)
        .join("\n")}`
    );
  }
}

// SITE-23 (AT-121): per-route recorded baseline. route-js-baseline.json is a
// committed snapshot of each route's first-load JavaScript; the check fails
// when a route grows more than JS_BASELINE_SLACK_PERCENT over its recorded
// number. Re-baselining is always a deliberate `check:export -- --rebaseline`
// run plus a commit, never an automatic rewrite.
export const JS_BASELINE_SLACK_PERCENT = 15;

const defaultJsBaselinePath = path.join(
  portalRoot,
  "scripts",
  "route-js-baseline.json"
);

export function loadJsBaseline(baselinePath = defaultJsBaselinePath) {
  if (!fs.existsSync(baselinePath)) return null;
  const parsed = JSON.parse(fs.readFileSync(baselinePath, "utf-8"));
  if (!parsed || typeof parsed !== "object" || Array.isArray(parsed)) {
    throw new Error(`Invalid JavaScript baseline file: ${baselinePath}`);
  }
  return parsed;
}

export function writeJsBaseline(
  rootDir = outDir,
  baselinePath = defaultJsBaselinePath
) {
  const measured = measureRouteJs(rootDir);
  const sorted = Object.fromEntries(
    [...measured.entries()].sort(([a], [b]) => a.localeCompare(b))
  );
  fs.writeFileSync(baselinePath, `${JSON.stringify(sorted, null, 2)}\n`);
  return measured.size;
}

// Fails when a route with a recorded baseline is more than slackPercent over
// it, naming the route, the measured bytes, the baseline and the limit.
// Routes without a baseline entry (new pages) are still gated by the
// absolute budget in validateJsBudget.
export function validateJsBaseline(
  rootDir = outDir,
  baseline,
  slackPercent = JS_BASELINE_SLACK_PERCENT
) {
  if (!baseline) return;

  const measured = measureRouteJs(rootDir);
  const failures = [];

  for (const [relativeFile, baselineBytes] of Object.entries(baseline)) {
    if (!measured.has(relativeFile)) continue;
    const totalBytes = measured.get(relativeFile);
    const limitBytes = Math.ceil((baselineBytes * (100 + slackPercent)) / 100);

    if (totalBytes > limitBytes) {
      failures.push(
        `${relativeFile}: ${totalBytes} bytes of JavaScript is more than ${slackPercent} percent over the recorded baseline of ${baselineBytes} bytes (limit ${limitBytes} bytes)`
      );
    }
  }

  if (failures.length > 0) {
    throw new Error(
      `Per-route JavaScript baseline exceeded:\n${failures
        .slice(0, 120)
        .join("\n")}\nIf this growth is intentional, re-baseline with: npm --prefix apps/portal run check:export -- --rebaseline`
    );
  }
}

function readJsonManifest(manifestPath, label) {
  if (!fs.existsSync(manifestPath)) {
    throw new Error(`Missing Next ${label}; run next build first`);
  }

  return JSON.parse(fs.readFileSync(manifestPath, "utf-8"));
}

function validateManifestRoutes() {
  const failures = [];

  if (fs.existsSync(prerenderManifestPath)) {
    const manifest = readJsonManifest(prerenderManifestPath, "prerender manifest");
    failures.push(
      ...Object.keys(manifest.routes ?? {}).filter((route) => !existsForUrl(route))
    );
  } else {
    const routesManifest = readJsonManifest(routesManifestPath, "routes manifest");
    const appPathRoutesManifest = readJsonManifest(
      appPathRoutesManifestPath,
      "app path routes manifest"
    );
    const staticRoutes = new Set(
      (routesManifest.staticRoutes ?? [])
        .map((entry) => entry.page)
        .filter((route) => route && route !== "/_not-found")
    );

    for (const route of Object.values(appPathRoutesManifest)) {
      if (!route || route.includes("[") || route === "/_not-found") continue;
      staticRoutes.add(route);
    }

    failures.push(
      ...Array.from(staticRoutes).filter((route) => !existsForUrl(route))
    );
  }

  if (failures.length > 0) {
    throw new Error(
      `Missing exported HTML for manifest routes:\n${failures
        .slice(0, 120)
        .join("\n")}`
    );
  }
}

export function validateRevealRoutePairs(
  rootDir = outDir,
  answerSourceDir = quizAnswersDir,
  quizRouteSourceDir = quizSourceDir
) {
  const expectedSolutionRevealRoutes = listRoutePaths("interview", rootDir).map(
    (route) => route.replace(/^\/interview\//, "/reveal/solution/")
  );
  const quizSlugs = new Set(listQuizSourceSlugs(quizRouteSourceDir));
  const quizAnswerSlugs = listQuizAnswerSourceSlugs(answerSourceDir);
  const orphanAnswerSlugs = quizAnswerSlugs.filter((slug) => !quizSlugs.has(slug));

  if (orphanAnswerSlugs.length > 0) {
    throw new Error(
      `Quiz answer files without matching quiz source:\n${orphanAnswerSlugs
        .slice(0, 120)
        .map((slug) => `${slug}-answers.md`)
        .join("\n")}`
    );
  }

  const expectedQuizAnswerRevealRoutes = quizAnswerSlugs.map(
    (slug) => `/reveal/quiz-answer/${slug}`
  );
  const expectedQuizRoutes = expectedQuizAnswerRevealRoutes.map((route) =>
    route.replace(/^\/reveal\/quiz-answer\//, "/quizzes/")
  );
  const failures = [
    ...expectedSolutionRevealRoutes.filter((route) => !existsForUrl(route, rootDir)),
    ...expectedQuizAnswerRevealRoutes.filter((route) => !existsForUrl(route, rootDir)),
    ...expectedQuizRoutes.filter((route) => !existsForUrl(route, rootDir)),
  ];

  if (failures.length > 0) {
    throw new Error(
      `Missing paired reveal, interview, or quiz pages:\n${failures
        .slice(0, 120)
        .join("\n")}`
    );
  }
}

// --- Coding topic pages carry their own problem list and solutions ---------
// Audit rows P1-CODING-01-F10 and P1-CODING-02-F05..F12: /coding/<topic> used to
// render README.md only, so PROBLEMS.md and the Java/Python files stayed on GitHub.
const codingSourceDir = path.join(repoRoot, "05-coding-problems");

/** React escapes text nodes as &, <, >, " and ' - match the rendered HTML exactly. */
function escapeRegExp(text) {
  return text.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
}

function escapeHtmlText(text) {
  return text
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#x27;");
}

function listNumberedCodingTopics(sourceDir = codingSourceDir) {
  if (!fs.existsSync(sourceDir)) return [];
  return fs
    .readdirSync(sourceDir, { withFileTypes: true })
    .filter((entry) => entry.isDirectory() && /^\d\d-/.test(entry.name))
    .map((entry) => entry.name)
    .sort();
}

/** Problem titles from either PROBLEMS.md shape: "## 1. Title" or a numbered bold list. */
export function problemTitles(markdown) {
  return [
    ...[...markdown.matchAll(/^##\s+(?:\d+\.\s*|Problem\s+\d+:\s*)?(.+?)\s*$/gm)].map((m) => m[1]),
    ...[...markdown.matchAll(/^\d+\.\s+\*\*(.+?)\*\*\s*$/gm)].map((m) => m[1]),
  ];
}

function sourceFiles(dir) {
  if (!fs.existsSync(dir)) return [];
  return fs
    .readdirSync(dir, { withFileTypes: true })
    .filter((entry) => entry.isFile())
    .map((entry) => path.join(dir, entry.name))
    .sort();
}

/** Fails when a coding topic page leaves out its PROBLEMS.md problems or its solution files. */
export function validateCodingTopicContent(
  rootDir = outDir,
  sourceDir = codingSourceDir
) {
  const failures = [];
  const topics = listNumberedCodingTopics(sourceDir);

  if (topics.length === 0) {
    throw new Error(`No coding topic folders found under ${sourceDir}`);
  }

  for (const topic of topics) {
    const topicDir = path.join(sourceDir, topic);
    const problemsPath = path.join(topicDir, "PROBLEMS.md");
    const codeFiles = ["java", "python"].flatMap((language) =>
      sourceFiles(path.join(topicDir, language)).map((file) => ({
        language,
        file,
        code: fs.readFileSync(file, "utf-8"),
      }))
    );
    if (!fs.existsSync(problemsPath) || codeFiles.length === 0) continue;

    const pagePath = path.join(rootDir, "coding", topic, "index.html");
    if (!fs.existsSync(pagePath)) {
      failures.push(`${topic}: no exported page at coding/${topic}/`);
      continue;
    }

    const html = fs
      .readFileSync(pagePath, "utf-8")
      .replace(flightScriptPattern, "");
    const problemsMarkdown = fs.readFileSync(problemsPath, "utf-8");
    const titles = problemTitles(problemsMarkdown);
    if (titles.length === 0) {
      failures.push(`${topic}: PROBLEMS.md lists no problems`);
    }
    const missingTitles = titles.filter(
      (title) => !html.includes(escapeHtmlText(title))
    );
    if (missingTitles.length > 0) {
      failures.push(
        `${topic}: problems missing from the page: ${missingTitles.slice(0, 3).join("; ")}`
      );
    }

    // Titles alone prove little: the README, the nav and the code also mention
    // problem names. These two only hold when the problems article itself is on
    // the page - its own H1 (rendered as the article's h2 heading) and its
    // problem-bank Practice links.
    const heading = problemsMarkdown.match(/^#\s+(.+?)\s*$/m);
    if (!heading) {
      failures.push(`${topic}: PROBLEMS.md has no H1 heading`);
    } else {
      const headingPattern = new RegExp(
        `<h2 id="[^"]*">${escapeRegExp(escapeHtmlText(heading[1]))}<a `
      );
      if (!headingPattern.test(html)) {
        failures.push(
          `${topic}: the problems section heading "${heading[1]}" is not on the page`
        );
      }
    }
    const practiceLinks = (problemsMarkdown.match(/problem-bank\//g) ?? []).length;
    // Problem-bank files open inside the site under /coding/practice/, so count both link forms.
    const practiceAnchors = (html.match(/problem-bank\/|href="[^"]*\/practice\/[^"]+"|href="practice\/[^"]+"/g) ?? []).length;
    if (practiceAnchors < practiceLinks) {
      failures.push(
        `${topic}: ${practiceAnchors} problem-bank links on the page, ${practiceLinks} in PROBLEMS.md`
      );
    }

    for (const language of ["Java", "Python"]) {
      if (!html.includes(`>${language}</button>`)) {
        failures.push(`${topic}: no ${language} code tab`);
      }
    }

    for (const { language, file, code } of codeFiles) {
      if (!code.trim()) continue;
      if (!html.includes(escapeHtmlText(code))) {
        failures.push(
          `${topic}: ${language}/${path.basename(file)} is not shown on the page`
        );
      }
    }
  }

  if (failures.length > 0) {
    throw new Error(
      `Coding topic pages are missing their problem list or code:\n${failures
        .slice(0, 120)
        .join("\n")}`
    );
  }
}

function main() {
  const rebaseline = process.argv.includes("--rebaseline");

  assertExists("index.html");
  assertExists("_next");
  for (const page of representativePages) assertExists(page);
  validateManifestRoutes();
  validateRevealRoutePairs();
  validateInternalLinks();
  validateCodingTopicContent();
  validateJsBudget();

  if (rebaseline) {
    const recorded = writeJsBaseline();
    console.log(
      `route-js-baseline: recorded ${recorded} routes in scripts/route-js-baseline.json`
    );
  }

  const baseline = loadJsBaseline();
  if (baseline) {
    validateJsBaseline(undefined, baseline);
  } else {
    console.log(
      "static-export: no recorded JavaScript baseline; absolute budget check only"
    );
  }

  console.log("static-export: ok");
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  main();
}
