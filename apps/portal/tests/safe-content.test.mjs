import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

async function importTypeScriptModule(relativePath) {
  const outputRoot = fs.mkdtempSync(path.join(os.tmpdir(), "portal-ts-test-"));
  const modulePaths = [
    "../src/content/safe-content.ts",
    "../src/content/reveal-markdown.ts",
  ];

  for (const candidate of modulePaths) {
    const modulePath = fileURLToPath(new URL(candidate, import.meta.url));
    if (!fs.existsSync(modulePath)) continue;

    const source = fs
      .readFileSync(modulePath, "utf-8")
      .replace('from "./safe-content";', 'from "./safe-content.mjs";');
    const transpiled = ts.transpileModule(source, {
      compilerOptions: {
        esModuleInterop: true,
        module: ts.ModuleKind.ES2022,
        target: ts.ScriptTarget.ES2022,
      },
    });
    const outputPath = path.join(
      outputRoot,
      path.basename(candidate).replace(/\.ts$/, ".mjs")
    );
    fs.writeFileSync(outputPath, transpiled.outputText);
  }

  const entryPath = path.join(
    outputRoot,
    path.basename(relativePath).replace(/\.ts$/, ".mjs")
  );
  return import(pathToFileURL(entryPath).href);
}

const { resolvePathWithinRoot, resolveRevealMarkdownPath } =
  await importTypeScriptModule("../src/content/safe-content.ts");
const { renderRevealMarkdown, pointerStubTarget } = await importTypeScriptModule(
  "../src/content/reveal-markdown.ts"
);

function makeFixtureRoot() {
  const root = fs.mkdtempSync(path.join(os.tmpdir(), "portal-safe-content-"));
  fs.mkdirSync(path.join(root, "solutions"), { recursive: true });
  fs.mkdirSync(path.join(root, "quizzes", "answers"), { recursive: true });
  for (const resourceRoot of [
    "study-plans",
    "cheatsheets",
    "interview-tips",
    "templates",
    "internal",
  ]) {
    fs.mkdirSync(path.join(root, "resources", resourceRoot), { recursive: true });
    fs.writeFileSync(
      path.join(root, "resources", resourceRoot, "known.md"),
      `# ${resourceRoot}\n`
    );
  }
  fs.writeFileSync(path.join(root, "solutions", "known.md"), "# Known\n");
  fs.writeFileSync(path.join(root, "quizzes", "answers", "known-answers.md"), "# Answers\n");
  fs.writeFileSync(path.join(root, "package.json"), "{}\n");
  fs.writeFileSync(path.join(root, ".env"), "SECRET=value\n");
  return root;
}

test("resolvePathWithinRoot allows markdown inside an approved root", () => {
  const root = makeFixtureRoot();

  const resolved = resolvePathWithinRoot(root, "solutions/known.md", {
    allowedRoots: ["solutions", "quizzes/answers"],
    requireMarkdown: true,
  });

  assert.equal(resolved, fs.realpathSync.native(path.join(root, "solutions", "known.md")));
});

test("resolvePathWithinRoot rejects traversal, encoded traversal, absolute paths, dotfiles, and non-markdown", () => {
  const root = makeFixtureRoot();
  const options = {
    allowedRoots: ["solutions", "quizzes/answers"],
    requireMarkdown: true,
  };

  for (const candidate of [
    "../README.md",
    "%2e%2e/README.md",
    "..\\README.md",
    "/etc/passwd",
    ".env",
    "package.json",
    "solutions/../package.json",
  ]) {
    assert.equal(resolvePathWithinRoot(root, candidate, options), null, candidate);
  }
});

test("default content boundary allows only public resource categories", () => {
  const root = makeFixtureRoot();

  for (const category of [
    "study-plans",
    "cheatsheets",
    "interview-tips",
    "templates",
  ]) {
    assert.equal(
      resolvePathWithinRoot(root, `resources/${category}/known.md`, {
        requireMarkdown: true,
      }),
      fs.realpathSync.native(path.join(root, "resources", category, "known.md")),
      category
    );
  }

  assert.equal(
    resolvePathWithinRoot(root, "resources/internal/known.md", {
      requireMarkdown: true,
    }),
    null
  );
  assert.equal(
    resolvePathWithinRoot(root, "resources/README.md", {
      requireMarkdown: true,
    }),
    null
  );
});

test("resolvePathWithinRoot rejects symlink escapes from an approved root", (t) => {
  const root = makeFixtureRoot();
  const external = fs.mkdtempSync(path.join(os.tmpdir(), "portal-safe-external-"));
  fs.writeFileSync(path.join(external, "secret.md"), "# Secret\n");
  const linkPath = path.join(root, "solutions", "escape.md");

  try {
    fs.symlinkSync(path.join(external, "secret.md"), linkPath);
  } catch (error) {
    t.skip(`symlink creation unavailable: ${error.message}`);
    return;
  }

  const resolved = resolvePathWithinRoot(root, "solutions/escape.md", {
    allowedRoots: ["solutions"],
    requireMarkdown: true,
  });

  assert.equal(resolved, null);
});

test("resolveRevealMarkdownPath resolves only server-owned solution and quiz answer ids", () => {
  const root = makeFixtureRoot();
  const options = {
    repoRoot: root,
    solutionEntries: [
      {
        type: "hld",
        slug: "url-shortener",
        solutionPath: "solutions/known.md",
      },
    ],
    quizSlugs: ["known"],
  };

  assert.equal(
    resolveRevealMarkdownPath(
      {
        kind: "solution",
        type: "hld",
        slug: "url-shortener",
      },
      options
    ),
    "solutions/known.md"
  );
  assert.equal(
    resolveRevealMarkdownPath(
      {
        kind: "quiz-answer",
        slug: "known",
      },
      options
    ),
    "quizzes/answers/known-answers.md"
  );
});

test("resolveRevealMarkdownPath rejects unknown ids and raw/path-like payloads", () => {
  const root = makeFixtureRoot();
  const options = {
    repoRoot: root,
    solutionEntries: [
      {
        type: "hld",
        slug: "url-shortener",
        solutionPath: "solutions/known.md",
      },
    ],
    quizSlugs: ["known"],
  };

  for (const request of [
    "../README.md",
    { kind: "solution", type: "hld", slug: "../url-shortener" },
    { kind: "solution", type: "hld", slug: "missing" },
    { kind: "quiz-answer", slug: "%2e%2e/design-patterns" },
    { kind: "quiz-answer", slug: "missing" },
    { kind: "unknown", slug: "design-patterns" },
  ]) {
    assert.equal(resolveRevealMarkdownPath(request, options), null, JSON.stringify(request));
  }
});

test("renderRevealMarkdown rejects forged requests before loading content", async () => {
  const root = makeFixtureRoot();
  const loadedPaths = [];
  const dependencies = {
    repoRoot: root,
    solutionEntries: [
      {
        type: "hld",
        slug: "url-shortener",
        solutionPath: "solutions/known.md",
      },
    ],
    quizSlugs: ["known"],
    loadFile(relativePath) {
      loadedPaths.push(relativePath);
      return fs.readFileSync(path.join(root, relativePath), "utf-8");
    },
    async renderMarkdown(markdown) {
      return { html: `<article>${markdown.trim()}</article>` };
    },
  };

  for (const request of [
    "../README.md",
    { kind: "solution", type: "hld", slug: "../url-shortener" },
    { kind: "solution", type: "hld", slug: "missing" },
    { kind: "quiz-answer", slug: "%2e%2e/design-patterns" },
    { kind: "quiz-answer", slug: "missing" },
  ]) {
    assert.equal(await renderRevealMarkdown(request, dependencies), null);
  }
  assert.deepEqual(loadedPaths, []);
});

test("renderRevealMarkdown renders known solution and quiz answer ids", async () => {
  const root = makeFixtureRoot();
  const loadedPaths = [];
  const renderedPaths = [];
  const dependencies = {
    repoRoot: root,
    solutionEntries: [
      {
        type: "hld",
        slug: "url-shortener",
        solutionPath: "solutions/known.md",
      },
    ],
    quizSlugs: ["known"],
    loadFile(relativePath) {
      loadedPaths.push(relativePath);
      return fs.readFileSync(path.join(root, relativePath), "utf-8");
    },
    async renderMarkdown(markdown, relativePath) {
      renderedPaths.push(relativePath);
      return { html: `<article>${markdown.trim()}</article>` };
    },
  };

  assert.equal(
    await renderRevealMarkdown(
      {
        kind: "solution",
        type: "hld",
        slug: "url-shortener",
      },
      dependencies
    ),
    "<article># Known</article>"
  );
  assert.equal(
    await renderRevealMarkdown(
      {
        kind: "quiz-answer",
        slug: "known",
      },
      dependencies
    ),
    "<article># Answers</article>"
  );
  assert.deepEqual(loadedPaths, ["solutions/known.md", "quizzes/answers/known-answers.md"]);
  assert.deepEqual(renderedPaths, ["solutions/known.md", "quizzes/answers/known-answers.md"]);
});

test("static reveal renderer keeps portal link rewriting enabled", () => {
  const sourcePath = fileURLToPath(new URL("../src/content/static-reveal.ts", import.meta.url));
  const source = fs.readFileSync(sourcePath, "utf-8");

  assert.match(source, /renderPortalMarkdown/);
  assert.match(source, /currentRoute/);
  assert.match(source, /listInterviewProblems/);
  assert.match(source, /solutionEntries:\s*interviewProblems/);
  assert.doesNotMatch(source, /renderMarkdown\s*}/);
});

test("reveal client components do not import server actions", () => {
  for (const component of [
    "../src/components/interview/SolutionReveal.tsx",
    "../src/components/interview/QuizViewer.tsx",
  ]) {
    const componentPath = fileURLToPath(new URL(component, import.meta.url));
    const source = fs.readFileSync(componentPath, "utf-8");

    assert.doesNotMatch(source, /@\/content\/actions/, component);
    assert.doesNotMatch(source, /fetchRevealMarkdown/, component);
  }
});

test("server action reveal boundary is removed for static export", () => {
  const actionsPath = fileURLToPath(new URL("../src/content/actions.ts", import.meta.url));

  assert.equal(fs.existsSync(actionsPath), false);
});

test("interview and quiz pages fetch reveal content from static routes", () => {
  const pagePaths = [
    "../src/app/interview/[type]/[project]/page.tsx",
    "../src/app/quizzes/[quiz]/page.tsx",
  ];

  for (const pagePath of pagePaths) {
    const sourcePath = fileURLToPath(new URL(pagePath, import.meta.url));
    const source = fs.readFileSync(sourcePath, "utf-8");

    assert.doesNotMatch(source, /renderStaticRevealMarkdown/, pagePath);
    assert.doesNotMatch(source, /solutionHtml|answersHtml/, pagePath);
    assert.match(source, /revealHref|answersHref/, pagePath);
  }
});

const repoRootForStubs = fileURLToPath(new URL("../../..", import.meta.url));

test("pointerStubTarget: only a short file with one STRONG-ANSWER link is a pointer", () => {
  const stub = "# T\n\nSee the [Strong Answer](../02-lld-projects/x-y/STRONG-ANSWER.md).\n";
  assert.equal(pointerStubTarget(stub, "solutions/lld-x-y.md"), "02-lld-projects/x-y/STRONG-ANSWER.md");
  const link = "[a](../02-lld-projects/x-y/STRONG-ANSWER.md)";
  const withHeadings = (n) =>
    Array.from({ length: n }, (_, i) => `${i === 0 ? "#" : "##"} H${i}`).join("\n\n") + "\n\n" + link;
  assert.equal(pointerStubTarget(withHeadings(4), "solutions/lld-x-y.md"), "02-lld-projects/x-y/STRONG-ANSWER.md");
  assert.equal(pointerStubTarget(withHeadings(5), "solutions/lld-x-y.md"), null);
  assert.equal(pointerStubTarget(stub + "\n```java\nclass A {}\n```\n", "solutions/lld-x-y.md"), null);
  const long = stub + Array.from({ length: 900 }, () => "word").join(" ");
  assert.equal(pointerStubTarget(long, "solutions/lld-x-y.md"), "02-lld-projects/x-y/STRONG-ANSWER.md");
  const two = stub + "[b](../02-lld-projects/z/STRONG-ANSWER.md)";
  assert.equal(pointerStubTarget(two, "solutions/lld-x-y.md"), null);
  const escape = "[a](../../../etc/STRONG-ANSWER.md)";
  assert.equal(pointerStubTarget(escape, "solutions/lld-x-y.md"), null);
  const hld = "[a](../04-hld-projects/x/STRONG-ANSWER.md)";
  assert.equal(pointerStubTarget(hld, "solutions/hld-x.md"), "04-hld-projects/x/STRONG-ANSWER.md");
  for (const bad of ["../03-hld-concepts/x/STRONG-ANSWER.md", "../05-coding-problems/x/STRONG-ANSWER.md", "../04-hld-projects/x/y/STRONG-ANSWER.md", "../04-hld-projects/X/STRONG-ANSWER.md"]) {
    assert.equal(pointerStubTarget(`[a](${bad})`, "solutions/hld-x.md"), null, bad);
  }
  assert.equal(pointerStubTarget("# T\n\nNo link here.", "solutions/lld-x-y.md"), null);
});

test("renderRevealMarkdown shows the STRONG-ANSWER text for a pointer stub", async () => {
  const files = {
    "solutions/lld-x-y.md": "# T\n\nSee the [Strong Answer](../02-lld-projects/x-y/STRONG-ANSWER.md).\n",
    "02-lld-projects/x-y/STRONG-ANSWER.md": "# Real answer\n\nThe full text.",
  };
  const rendered = [];
  const root = makeFixtureRoot();
  fs.writeFileSync(path.join(root, "solutions", "lld-x-y.md"), files["solutions/lld-x-y.md"]);
  const html = await renderRevealMarkdown(
    { kind: "solution", type: "lld", slug: "x-y" },
    {
      repoRoot: root,
      solutionEntries: [{ type: "lld", slug: "x-y", solutionPath: "solutions/lld-x-y.md" }],
      quizSlugs: [],
      loadFile: (p) => files[p] ?? null,
      renderMarkdown: async (md, p) => {
        rendered.push([p, md]);
        return { html: md };
      },
    }
  );
  assert.equal(html, files["02-lld-projects/x-y/STRONG-ANSWER.md"]);
  assert.deepEqual(rendered, [["02-lld-projects/x-y/STRONG-ANSWER.md", files["02-lld-projects/x-y/STRONG-ANSWER.md"]]]);
});

test("every wrapper in solutions/ resolves to its STRONG-ANSWER and real solutions stay untouched", () => {
  const dir = path.join(repoRootForStubs, "solutions");
  const stubs = [];
  const untouchedWithLink = [];
  for (const file of fs.readdirSync(dir).filter((f) => f.endsWith(".md")).sort()) {
    const rel = `solutions/${file}`;
    const raw = fs.readFileSync(path.join(dir, file), "utf-8");
    const target = pointerStubTarget(raw, rel);
    if (!target) {
      if (/STRONG-ANSWER\.md\)/.test(raw)) untouchedWithLink.push(file);
      continue;
    }
    const abs = path.join(repoRootForStubs, target);
    assert.ok(fs.existsSync(abs), `${rel} points to missing ${target}`);
    const targetWords = fs.readFileSync(abs, "utf-8").split(/\s+/).length;
    assert.ok(targetWords >= (target.startsWith("04-hld-projects/") ? 250 : 400), `${target} is too short`);
    assert.ok(raw.split(/\s+/).length < 250, `${rel} is longer than a wrapper`);
    stubs.push(file);
  }
  // Audit RW-064 (short interview pages, 2026-12): 33 pointer pages were rewritten as standalone
  // 350 to 550 word answers that still link to their STRONG-ANSWER. They are no longer wrappers.
  const rewritten = ["hld-ad-click-aggregator.md", "hld-job-scheduler.md", "hld-live-comments.md", "hld-metrics-monitoring.md", "hld-online-auction.md", "hld-payment-system.md", "hld-price-tracking-service.md", "hld-social-post-search.md", "hld-web-crawler.md", "lld-ad-click-aggregator.md", "lld-car-rental.md", "lld-chess-game.md", "lld-elevator-system.md", "lld-finite-state-machine.md", "lld-hotel-reservation.md", "lld-job-scheduler.md", "lld-library-management.md", "lld-linkedin-connection.md", "lld-live-comments.md", "lld-message-queue.md", "lld-movie-ticket-booking.md", "lld-online-shopping-cart.md", "lld-price-tracking-service.md", "lld-rate-limiter.md", "lld-restaurant-management.md", "lld-ride-sharing-system.md", "lld-snake-and-ladder.md", "lld-splitwise.md", "lld-task-planner.md", "lld-tic-tac-toe.md", "lld-web-crawler.md", "lld-webhook-dispatcher.md", "lld-youtube-top-k.md"];
  for (const f of rewritten) {
    const raw = fs.readFileSync(path.join(dir, f), "utf-8");
    assert.ok(!stubs.includes(f), `${f} should be a standalone answer, not a wrapper`);
    assert.ok(raw.split(/\s+/).length >= 300, `${f} is too short for a standalone answer`);
    assert.ok(/STRONG-ANSWER\.md\)/.test(raw), `${f} lost its link to the canonical answer`);
  }
  assert.equal(stubs.filter((f) => f.startsWith("hld-")).length, 0);
  for (const f of ["lld-task-planner.md", "lld-deck-of-cards.md", "lld-payment-system.md", "lld-atm-system.md", "lld-lru-cache.md", "lld-parking-lot.md", "lld-library-management.md"]) {
    assert.ok(stubs.includes(f) || untouchedWithLink.includes(f), f);
  }
  // No remaining HLD solution carries the generic template phrases.
  for (const file of fs.readdirSync(dir).filter((f) => f.startsWith("hld-") && f.endsWith(".md"))) {
    const raw = fs.readFileSync(path.join(dir, file), "utf-8");
    assert.equal(/Clarify FR\/NFR and hard constraints|Clarify core functional requirements and strict out-of-scope|Present explicit read path, write path, and async path/.test(raw), false, file);
  }
  // Real content that cites the strong answer (code fences or a full outline) is not replaced.
  const realContent = [
    "lld-amazon-locker.md", "lld-connect-four.md", "lld-instagram-core.md", "lld-logging-framework.md",
    "lld-meeting-room-scheduler.md", "lld-multi-policy-cache.md", "lld-online-auction.md",
    "lld-social-post-search.md", "lld-stack-overflow.md", "lld-text-editor.md", "lld-unix-vfs.md",
  ];
  // Pages that cite the strong answer and are not wrappers: the original real solutions plus
  // the pages rewritten as standalone answers (checked above).
  assert.deepEqual(
    untouchedWithLink.filter((f) => !rewritten.includes(f)),
    realContent
  );
});
