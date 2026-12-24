import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test from "node:test";
import { createRequire } from "node:module";
import { fileURLToPath, pathToFileURL } from "node:url";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const require = createRequire(path.join(portalRoot, "package.json"));
const ts = require("typescript");
const dir = fs.mkdtempSync(path.join(portalRoot, ".tmp-casing-"));
test.after(() => fs.rmSync(dir, { recursive: true, force: true }));
const read = (rel) => fs.readFileSync(path.join(portalRoot, rel), "utf-8");
const compile = (src) =>
  ts.transpileModule(src, { compilerOptions: { module: ts.ModuleKind.ES2022, target: ts.ScriptTarget.ES2022 } }).outputText;
fs.writeFileSync(path.join(dir, "slug-title.mjs"), compile(read("src/lib/slug-title.ts")));
const st = await import(pathToFileURL(path.join(dir, "slug-title.mjs")).href);
const site = await import(pathToFileURL(path.join(portalRoot, "site-config.mjs")).href);
const { slugToTitle, WORD_CASING, SMALL_WORDS, SLUG_TITLES } = st;

test("slugToTitle gives the audit's named rows their proper casing", () => {
  const rows = {
    dns: "DNS",
    dynamodb: "DynamoDB",
    "linkedin-feed": "LinkedIn Feed",
    "meta-memcache-tao": "Meta Memcache TAO",
    "whatsapp-messaging": "WhatsApp Messaging",
    "youtube-video": "YouTube Video",
    "social-graph-engine-tao": "Social Graph Engine TAO",
    "sql-vs-nosql": "SQL vs NoSQL",
    grpc: "gRPC",
    "http-https": "HTTP/HTTPS",
    "09-bfs": "09 BFS",
    "08-dfs": "08 DFS",
    "lld-interview-framework": "LLD Interview Framework",
    "practice-hld": "Practice HLD",
    "wal-and-lsm-trees": "WAL and LSM Trees",
    "chatgpt-clone": "ChatGPT Clone",
    solid: "Solid",
    "genai-systems": "GenAI Systems",
    "api-gateway": "API Gateway",
    "lambda-vs-fargate": "Lambda vs Fargate",
    "two-phase-and-three-phase-commit": "Two Phase and Three Phase Commit",
    "rbac-abac-rebac": "RBAC ABAC ReBAC",
    "ai-coding-interview": "AI Coding Interview",
    "parking-lot": "Parking Lot",
    "of-mice": "Of Mice",
    "interview-qa": "Interview Q&A",
    "oauth-jwts": "OAuth JWTs",
    "event-loop-io-threads": "Event Loop I/O Threads",
    "acl-and-ann": "ACL and ANN",
    "cdc-mvcc-sse": "CDC MVCC SSE",
    "tpot-ttft-vdb": "TPOT TTFT VDB",
    "rabbitmq-vs-kafka": "RabbitMQ vs Kafka",
    "2pc-vs-3pc": "2PC vs 3PC",
    DNS: "DNS",
    "Linkedin-Feed": "LinkedIn Feed",
  };
  for (const [slug, title] of Object.entries(rows)) assert.equal(slugToTitle(slug), title, slug);
});

test("every entry in the casing table is applied, and only whole words match", () => {
  const entries = Object.entries(WORD_CASING);
  assert.ok(entries.length > 60);
  for (const [word, cased] of entries) {
    assert.equal(slugToTitle(`x-${word}-y`), `X ${cased} Y`, word);
    assert.equal(slugToTitle(word), cased, word);
  }
  // not a substring match
  assert.equal(slugToTitle("sqlite"), "Sqlite");
  assert.equal(slugToTitle("capacity-planning"), "Capacity Planning");
  assert.equal(slugToTitle("restaurant-finder"), "Restaurant Finder");
  assert.equal(slugToTitle("idempotency"), "Idempotency");
  assert.equal(slugToTitle("dryer"), "Dryer");
  assert.equal(slugToTitle("ai-agents"), "AI Agents");
  // table keys are lowercase, values are never plain capitalization
  for (const [word, cased] of entries) {
    assert.equal(word, word.toLowerCase());
    assert.notEqual(cased, word.charAt(0).toUpperCase() + word.slice(1), `${word} needs no entry`);
  }
});

test("small words stay lowercase except at the start; whole-slug titles win", () => {
  for (const w of SMALL_WORDS) {
    assert.equal(slugToTitle(`big-${w}-small`), `Big ${w} Small`, w);
    assert.equal(slugToTitle(`${w}-small`), `${w.charAt(0).toUpperCase()}${w.slice(1)} Small`, w);
  }
  assert.ok(SMALL_WORDS.has("vs") && SMALL_WORDS.has("and") && SMALL_WORDS.has("of") && SMALL_WORDS.has("to"));
  assert.equal(SLUG_TITLES["http-https"], "HTTP/HTTPS");
  assert.equal(slugToTitle("http-https"), "HTTP/HTTPS");
  assert.equal(slugToTitle("http-and-https"), "HTTP and HTTPS");
});

test("slugToTitle imported through utils.ts is the same function", async () => {
  fs.writeFileSync(path.join(dir, "sections.mjs"), "export const PORTAL_SECTIONS = [];\n");
  fs.writeFileSync(
    path.join(dir, "utils.mjs"),
    compile(read("src/lib/utils.ts")).replace('"@/lib/slug-title"', '"./slug-title.mjs"').replace('"@/lib/sections"', '"./sections.mjs"')
  );
  const utils = await import(pathToFileURL(path.join(dir, "utils.mjs")).href);
  assert.equal(utils.slugToTitle, slugToTitle);
  assert.equal(utils.slugToTitle("meta-memcache-tao"), "Meta Memcache TAO");
});

test("callers use the shared helper instead of their own capitalizer", () => {
  for (const f of ["src/lib/utils.ts", "src/content/diagram-paths.ts", "src/content/route-manifest.ts", "src/content/resource-policy.ts", "src/content/interviews.ts"]) {
    const s = read(f);
    assert.match(s, /slug-title"/, `${f} imports slug-title`);
    assert.ok(!/charAt\(0\)\.toUpperCase\(\) \+ word\.slice\(1\)/.test(s), `${f} has no private capitalizer`);
  }
});

test("interview coding-pack and fallback titles go through slugToTitle", () => {
  const s = read("src/content/interviews.ts");
  assert.match(s, /CODING_PACK_TITLES\[slug\] \?\?\s+slugToTitle\(slug\)/);
  assert.match(read("src/content/route-manifest.ts"), /title: `\$\{slugToTitle\(slug\)\} Quiz`/);
  assert.match(read("src/content/resource-policy.ts"), /return slugToTitle\(slug\);/);
});

test("hard-coded interview problem titles follow the same casing as slug titles", () => {
  const data = read("src/components/interview/interview-data.ts");
  const entries = [...data.matchAll(/slug: "([^"]+)",\s*title: "([^"]+)"/g)];
  assert.ok(entries.length >= 90);
  const wrong = new Map(Object.entries(WORD_CASING).map(([w, c]) => [w.charAt(0).toUpperCase() + w.slice(1), c]));
  const problems = [];
  for (const [, slug, title] of entries) {
    const words = title.split(/[\s/()]+/);
    for (const w of words) if (wrong.has(w)) problems.push(`${slug}: ${w} -> ${wrong.get(w)}`);
    words.slice(1).forEach((w) => {
      if (SMALL_WORDS.has(w.toLowerCase()) && w !== w.toLowerCase()) problems.push(`${slug}: ${w}`);
    });
  }
  assert.deepEqual(problems, []);
  for (const [slug, title] of [["atm-system", "ATM System"], ["lru-cache", "LRU Cache"], ["unix-vfs", "Unix VFS"], ["linkedin-connection", "LinkedIn Connection"], ["youtube-top-k", "YouTube Top K"], ["deck-of-cards", "Deck of Cards"]]) {
    assert.ok(entries.some((e) => e[1] === slug && e[2] === title), `${slug} -> ${title}`);
  }
});

test("buildMetaDescription does not stop at an abbreviation or a list number", () => {
  const d = (html) => site.buildMetaDescription(html);
  assert.equal(d("<p>Lambda vs. Fargate is a trade-off. Next.</p>"), "Lambda vs. Fargate is a trade-off.");
  assert.equal(d("<h1>WebSockets Theory 1. Intro</h1><p>Real text. More.</p>"), "WebSockets Theory 1. Intro Real text.");
  assert.equal(d("<p>Use caching, queues, etc. to scale. Then more.</p>"), "Use caching, queues, etc. to scale.");
  assert.equal(d("<p>See e.g. Redis. Next.</p>"), "See e.g. Redis.");
  assert.equal(d("<p>Plain sentence. Second.</p>"), "Plain sentence.");
  assert.equal(d("<p>Wait! Really?</p>"), "Wait!");
  assert.equal(d("<p>Is it etc? Yes.</p>"), "Is it etc?");
  assert.equal(d("<p>Go 1? Yes.</p>"), "Go 1?");
  assert.equal(d("<p>Is it? Yes.</p>"), "Is it?");
  assert.equal(d("<p>Ends with vs.</p>"), "Ends with vs.");
  assert.equal(d(""), "");
  assert.equal(d("<pre>code. more.</pre>"), "");
  assert.equal(d("<p>One two 3. Four.</p>"), "One two 3. Four.");
});

const outDir = path.join(portalRoot, "out");
test("export: no page title carries a miscased technical word or capitalized joining word", (t) => {
  if (!fs.existsSync(outDir)) return t.diagnostic("apps/portal/out not built; export check skipped.");
  const titles = [];
  const walk = (d) => {
    for (const e of fs.readdirSync(d, { withFileTypes: true })) {
      const p = path.join(d, e.name);
      if (e.isDirectory()) walk(p);
      else if (e.name === "index.html") {
        const m = fs.readFileSync(p, "utf-8").match(/<title>(.*?)<\/title>/);
        titles.push([path.relative(outDir, p), m[1].replace(/&amp;/g, "&")]);
      }
    }
  };
  walk(outDir);
  assert.ok(titles.length > 700);
  const wrong = Object.entries(WORD_CASING).map(([w]) => w.charAt(0).toUpperCase() + w.slice(1));
  const problems = [];
  for (const [file, title] of titles) {
    const words = title.split(/[\s/()]+/);
    for (const w of words) if (wrong.includes(w)) problems.push(`${file}: "${w}" in "${title}"`);
    words.slice(1).forEach((w, i) => {
      if (["And", "Of", "Vs", "To", "For", "The", "In", "On", "Or"].includes(w) && words[i] !== "Practice") problems.push(`${file}: capitalized "${w}" in "${title}"`);
    });
  }
  assert.deepEqual(problems, []);
  const byFile = new Map(titles);
  assert.equal(byFile.get("hld-concepts/dns/index.html"), "DNS (HLD Concept)");
  assert.equal(byFile.get("hld-concepts/dynamodb/index.html"), "DynamoDB (HLD Concept)");
  assert.equal(byFile.get("case-studies/linkedin-feed/index.html"), "LinkedIn Feed");
  assert.equal(byFile.get("case-studies/meta-memcache-tao/index.html"), "Meta Memcache TAO");
  assert.equal(byFile.get("case-studies/whatsapp-messaging/index.html"), "WhatsApp Messaging");
  assert.equal(byFile.get("case-studies/youtube-video/index.html"), "YouTube Video");
});

test("export: no meta description stops at an abbreviation or a list number", (t) => {
  if (!fs.existsSync(outDir)) return t.diagnostic("apps/portal/out not built; export check skipped.");
  const bad = [];
  const walk = (d) => {
    for (const e of fs.readdirSync(d, { withFileTypes: true })) {
      const p = path.join(d, e.name);
      if (e.isDirectory()) walk(p);
      else if (e.name === "index.html") {
        const m = fs.readFileSync(p, "utf-8").match(/<meta name="description" content="([^"]*)"/);
        const text = (m?.[1] ?? "").replace(/&amp;/g, "&");
        if (/\b(vs|etc|e\.g|i\.e|approx)\.$/i.test(text) || /(^|\s)\d+\.$/.test(text)) bad.push(`${path.relative(outDir, p)}: ${text}`);
      }
    }
  };
  walk(outDir);
  assert.deepEqual(bad, []);
});

// Words that are also ordinary English in their capitalized form; headings written by hand may use them.
const ENGLISH = new Set(["Cap", "Dry", "Rest", "Acid", "Kiss", "Id", "Os", "Rum", "Swim", "Aba", "Ann", "Sse", "Wal", "Qa"]);
test("export: no h1-h4 heading, breadcrumb or label spells a technical name in its slug-title form", (t) => {
  if (!fs.existsSync(outDir)) return t.diagnostic("apps/portal/out not built; export check skipped.");
  const wrong = new Map(
    Object.entries(WORD_CASING)
      .map(([w, c]) => [w.charAt(0).toUpperCase() + w.slice(1), c])
      .filter(([w]) => !ENGLISH.has(w))
  );
  const problems = [];
  const walk = (d) => {
    for (const e of fs.readdirSync(d, { withFileTypes: true })) {
      const p = path.join(d, e.name);
      if (e.isDirectory()) walk(p);
      else if (e.name === "index.html") {
        const html = fs.readFileSync(p, "utf-8").replace(/<(pre|script|style)\b[\s\S]*?<\/\1>/g, "");
        for (const m of html.matchAll(/<(h[1-4]|title|a|button|summary|label)\b[^>]*>([^<]*)</g)) {
          for (const w of m[2].replace(/&amp;/g, "&").match(/[A-Za-z0-9]+/g) ?? []) {
            if (wrong.has(w)) problems.push(`${path.relative(outDir, p)}: <${m[1]}> "${m[2].trim().slice(0, 60)}" has ${w}`);
          }
        }
      }
    }
  };
  walk(outDir);
  assert.deepEqual(problems.slice(0, 20), []);
});
import "./require-export.mjs";
