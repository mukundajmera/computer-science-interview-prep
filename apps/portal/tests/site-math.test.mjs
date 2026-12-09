import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test, { after } from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

const tempDir = fs.mkdtempSync(
  path.join(fileURLToPath(new URL(".", import.meta.url)), ".tmp-math-")
);
after(() => fs.rmSync(tempDir, { recursive: true, force: true }));

const repoRoot = fileURLToPath(new URL("../../../", import.meta.url));

async function importLoaderModule() {
  for (const name of ["safe-content", "loader"]) {
    const modulePath = fileURLToPath(new URL(`../src/content/${name}.ts`, import.meta.url));
    const source = fs
      .readFileSync(modulePath, "utf-8")
      .replace('from "./safe-content";', 'from "./safe-content.mjs";');
    const out = ts.transpileModule(source, {
      compilerOptions: {
        esModuleInterop: true,
        module: ts.ModuleKind.ES2022,
        target: ts.ScriptTarget.ES2022,
      },
    });
    fs.writeFileSync(path.join(tempDir, `${name}.mjs`), out.outputText);
  }
  return import(pathToFileURL(path.join(tempDir, "loader.mjs")).href);
}

const { renderMarkdown, looksLikeCurrencyProse } = await importLoaderModule();

test("inline math becomes KaTeX markup with MathML, not raw dollar text", async () => {
  const { html } = await renderMarkdown("Speedup $\\frac{a}{b} \\approx 1.78\\times$ here");
  assert.match(html, /class="katex"/);
  assert.match(html, /<math /);
  assert.doesNotMatch(html, /\$\\frac/);
});

test("double-dollar math renders as a matrix, and a fenced math block renders as a block", async () => {
  const one = await renderMarkdown(
    "$$ f = \\begin{pmatrix} a & b \\\\ c & d \\end{pmatrix} $$"
  );
  assert.match(one.html, /class="katex"/);
  assert.match(one.html, /<mtable/);
  assert.doesNotMatch(one.html, /\$\$/);
  const block = await renderMarkdown("$$\nx^2 + y^2 = z^2\n$$\n");
  assert.match(block.html, /class="katex-display"/);
});

test("prices between two dollar signs stay text", async () => {
  for (const md of [
    "It costs $5 and later $10 total.",
    "A $50 vehicle booked for 3 days, then a $12 fee.",
    "| Cost per 1K tokens | $___/$___ | pricing |",
    "Withdraw $270 today and $1,000 tomorrow.",
    "(denominations: $100, $50, $20, $10)",
    "tiers $100,$50,$20 apply",
    "costs $5, $10 or $20 each",
    "Total of $495.00 is $450 plus $45 tax",
    "| EQUAL | Divide equally | $100 / 4 = $25 each |",
  ]) {
    const { html } = await renderMarkdown(md);
    assert.doesNotMatch(html, /class="katex"/, md);
    assert.match(html, /\$/, md);
  }
});

test("currency guard keeps equations and flags prose", () => {
  for (const eq of [
    "512 \\times 512 = 262,144",
    "O(n^2)",
    "\\text{For any two locks } L_a \\text{ and } L_b",
    "2^{16} = 65,536",
    "\\alpha \\to 1",
    "x",
    "512^2 = 262,144",
    "10 \\times 10,100 = 101,000",
    "2f + 1",
    "99.99\\%",
    "100\\text{k}+",
    "10000",
    "2f",
    "43,000",
    "1024, 4096, 65536",
    "50\\%+",
    "2^3 ",
    "2_i,",
    "2{a} ",
    "0.0",
    "0 \\le \\varepsilon \\le 1",
  ]) {
    assert.equal(looksLikeCurrencyProse(eq), false, eq);
  }
  for (const prose of [
    "50 to Account B, and simultaneously, Account B transfers ",
    "5 per kg waived at ",
    "___/",
    "0.012/GB. Lower storage cost, but incurs a data retrieval fee (",
    "1 coins. A user inserts ",
    "Google and Apple prices ",
    "100, ",
    "50, ",
    "495.00 is ",
    "5, ",
    "100 / 4 = ",
    "100,",
    "5/",
    "5 + ",
    "10 - ",
  ]) {
    assert.equal(looksLikeCurrencyProse(prose), true, prose);
  }
});

test("code spans and fenced code are not typeset, and a bad formula does not throw", async () => {
  const md = "Bad $\\foo{x$ and `code $x$`\n\n```\n$notmath$\n```\n";
  const { html } = await renderMarkdown(md);
  assert.match(html, /katex-error/);
  assert.match(html, /<code>code \$x\$<\/code>/);
  assert.match(html, /<pre><code>\$notmath\$/);
});

test("raw HTML inside math source is not executed", async () => {
  const { html } = await renderMarkdown('Try $<img src=x onerror=alert(1)>$ now');
  assert.doesNotMatch(html, /<img/i);
  assert.doesNotMatch(html, /<script/i);
  const display = await renderMarkdown("$$\n<img src=x onerror=alert(1)>\n$$\n");
  assert.doesNotMatch(display.html, /<img/i);
});

test("KaTeX trust is off: no links or images from math source", async () => {
  const { html } = await renderMarkdown("Try $\\href{javascript:alert(1)}{click}$ and $\\includegraphics{x.png}$");
  assert.doesNotMatch(html, /<a /i);
  assert.doesNotMatch(html, /href=/i);
  assert.doesNotMatch(html, /<img/i);
});

test("every Markdown file renders without a KaTeX parse error", async () => {
  const skip = new Set([".git", "node_modules", ".next", "out", "docs"]);
  const files = [];
  (function walk(dir) {
    for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
      if (entry.isDirectory()) {
        if (!skip.has(entry.name)) walk(path.join(dir, entry.name));
      } else if (entry.name.endsWith(".md")) files.push(path.join(dir, entry.name));
    }
  })(repoRoot);
  const offenders = [];
  let typeset = 0;
  for (const file of files) {
    const text = fs.readFileSync(file, "utf-8");
    if (!text.includes("$")) continue;
    const { html } = await renderMarkdown(text);
    typeset += (html.match(/class="katex"/g) ?? []).length;
    if (html.includes("katex-error")) offenders.push(path.relative(repoRoot, file));
  }
  assert.ok(typeset > 1000, `only ${typeset} formulas rendered; math is not wired up`);
  assert.deepEqual(offenders, []);
});

test("math in a heading reads once in the contents list, without TeX source", async () => {
  const source = fs.readFileSync(
    fileURLToPath(new URL("../src/content/heading-anchors.ts", import.meta.url)),
    "utf-8"
  );
  const out = ts.transpileModule(source, {
    compilerOptions: { module: ts.ModuleKind.ES2022, target: ts.ScriptTarget.ES2022 },
  });
  fs.writeFileSync(path.join(tempDir, "heading-anchors.mjs"), out.outputText);
  const { buildArticleOutline } = await import(
    pathToFileURL(path.join(tempDir, "heading-anchors.mjs")).href
  );
  const { html } = await renderMarkdown(
    "## Replication for $100\\text{PB}$ Scale\n\n## Trees ($\\text{B}^\\varepsilon$-Trees)\n\n## CFT: $n<3$ & more\n"
  );
  const { sections, headings } = buildArticleOutline([{ html }]);
  assert.deepEqual(
    headings.map((h) => h.text),
    ["Replication for 100PB Scale", "Trees (Bε-Trees)", "CFT: n<3 & more"]
  );
  assert.equal(headings[0].id, "replication-for-100pb-scale");
  assert.match(sections[0].html, /class="katex"/);
});
