import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test, { after } from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

const tempDir = fs.mkdtempSync(
  path.join(fileURLToPath(new URL(".", import.meta.url)), ".tmp-highlighting-")
);

after(() => {
  fs.rmSync(tempDir, { recursive: true, force: true });
});

async function importLoaderModule() {
  const modulePaths = [
    "../src/content/safe-content.ts",
    "../src/content/loader.ts",
  ];

  for (const candidate of modulePaths) {
    const modulePath = fileURLToPath(new URL(candidate, import.meta.url));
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
      tempDir,
      path.basename(candidate).replace(/\.ts$/, ".mjs")
    );
    fs.writeFileSync(outputPath, transpiled.outputText);
  }

  return import(pathToFileURL(path.join(tempDir, "loader.mjs")).href);
}

const { renderMarkdown } = await importLoaderModule();

function relativeLuminance(hex) {
  const channels = hex.length === 4
    ? [...hex.slice(1)].map((channel) => Number.parseInt(channel + channel, 16))
    : hex.slice(1).match(/../g).map((channel) => Number.parseInt(channel, 16));
  const [red, green, blue] = channels.map((channel) => {
    const value = channel / 255;
    return value <= 0.04045 ? value / 12.92 : ((value + 0.055) / 1.055) ** 2.4;
  });
  return 0.2126 * red + 0.7152 * green + 0.0722 * blue;
}

function contrastRatio(foreground, background) {
  const values = [relativeLuminance(foreground), relativeLuminance(background)].sort((a, b) => b - a);
  return (values[0] + 0.05) / (values[1] + 0.05);
}

test("adjusted Shiki token colors meet WCAG AA on their code backgrounds", () => {
  const loaderPath = fileURLToPath(new URL("../src/content/loader.ts", import.meta.url));
  const loader = fs.readFileSync(loaderPath, "utf-8");
  const chosenColors = [
    { color: "#b54708", background: "#fff", scope: '"variable", "#e36209", "#b54708"' },
    { color: "#959da5", background: "#24292e", scope: '"comment", "#6a737d", "#959da5"' },
  ];

  for (const { color, background, scope } of chosenColors) {
    assert.ok(loader.includes(scope), `loader applies ${color} to the intended token scope`);
    assert.ok(contrastRatio(color, background) >= 4.5, `${color} on ${background} is below 4.5:1`);
  }

});

test("Java and Python fenced blocks receive dual-theme token spans", async () => {
  const md = [
    "```java",
    "public class Main {",
    '  public static void main(String[] args) { System.out.println("hi"); }',
    "}",
    "```",
    "",
    "```python",
    "def greet(name: str) -> str:",
    '    return f"hello {name}"',
    "```",
  ].join("\n");

  const { html } = await renderMarkdown(md);

  assert.match(html, /data-rehype-pretty-code-figure/);
  assert.match(html, /data-language="java"/);
  assert.match(html, /data-language="python"/);
  assert.match(html, /data-theme="github-light github-dark"/);
  assert.match(html, /<span[^>]*style="[^"]*--shiki-light:[^"]*--shiki-dark:/);
});

test("SQL, JSON, bash, YAML, and TypeScript fenced blocks highlight cleanly", async () => {
  const md = [
    "```sql",
    "SELECT id, name FROM users WHERE active = true;",
    "```",
    "",
    "```json",
    '{"service": "auth", "replicas": 3}',
    "```",
    "",
    "```bash",
    'echo "deploying"',
    "```",
    "",
    "```yaml",
    "replicas: 3",
    "```",
    "",
    "```typescript",
    "export const port: number = 8080;",
    "```",
  ].join("\n");

  const { html } = await renderMarkdown(md);

  for (const lang of ["sql", "json", "bash", "yaml", "typescript"]) {
    assert.match(html, new RegExp(`data-language="${lang}"`), lang);
  }
  assert.match(html, /<span[^>]*style="[^"]*--shiki-light:/);
});

test("mermaid fenced blocks stay untouched with class language-mermaid and raw text", async () => {
  const diagram = "flowchart LR\n  Client --> Gateway\n  Gateway --> Service";
  const md = ["```mermaid", diagram, "```"].join("\n");

  const { html } = await renderMarkdown(md);

  assert.doesNotMatch(html, /data-rehype-pretty-code-figure/);
  assert.match(html, /<pre><code class="language-mermaid">[\s\S]*flowchart LR/);
  assert.match(html, /Gateway --&gt; Service|Gateway --> Service/);
  assert.doesNotMatch(html, /--shiki-light/);
});

test("unknown fenced block languages fall back to plain text without throwing", async () => {
  const md = ["```unknownlang123", "hello world", "```"].join("\n");

  const { html } = await renderMarkdown(md);

  assert.match(html, /data-language="unknownlang123"/);
  assert.match(html, /hello world/);
});

test("script elements in markdown are still stripped after highlighting", async () => {
  const md = [
    "Hello",
    "",
    '<script>alert("xss")</script>',
    "",
    "```python",
    "x = 1",
    "```",
  ].join("\n");

  const { html } = await renderMarkdown(md);

  assert.doesNotMatch(html, /<script/i);
  assert.doesNotMatch(html, /alert\(/);
  assert.match(html, /data-language="python"/);
});

test("globals.css wires dual-theme CSS variables and horizontal pre scrolling", () => {
  const cssPath = fileURLToPath(new URL("../src/app/globals.css", import.meta.url));
  const css = fs.readFileSync(cssPath, "utf-8");

  assert.match(css, /\.prose pre\s*\{[^}]*overflow-x:\s*auto/);
  assert.match(css, /var\(--shiki-light\)/);
  assert.match(css, /\.dark\s+\.prose\s+pre\[data-theme\*=" "\][\s\S]*var\(--shiki-dark-bg\)/);
  assert.match(css, /\.dark\s+\.prose\s+code\[data-theme\*=" "\][\s\S]*var\(--shiki-dark\)/);
});
