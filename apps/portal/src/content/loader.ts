import fs from "fs";
import matter from "gray-matter";
import remarkGfm from "remark-gfm";
import remarkMath from "remark-math";
import rehypeKatex from "rehype-katex";
import type { Options as KatexOptions } from "rehype-katex";
import rehypePrettyCode from "rehype-pretty-code";
import rehypeSanitize, { defaultSchema } from "rehype-sanitize";
import type { Options as SanitizeSchema } from "rehype-sanitize";
import githubLight from "shiki/themes/github-light.mjs";
import githubDark from "shiki/themes/github-dark.mjs";
import { unified } from "unified";
import type { Element, Properties, Root, RootContent } from "hast";
import type { Plugin } from "unified";
import remarkParse from "remark-parse";
import remarkRehype from "remark-rehype";
import rehypeStringify from "rehype-stringify";
import {
  resolveRepoDirectoryPath,
  resolveRepoMarkdownPath,
} from "./safe-content";

interface RenderMarkdownOptions {
  rewriteHref?: (href: string) => string;
}

interface ContentPathOptions {
  allowedRoots?: string[];
}

function isElement(node: Root | RootContent): node is Element {
  return node.type === "element";
}

function rewriteLinkNodes(
  node: Root | RootContent,
  rewriteHref: (href: string) => string
) {
  if (
    isElement(node) &&
    node.tagName === "a" &&
    node.properties &&
    typeof node.properties.href === "string"
  ) {
    node.properties.href = rewriteHref(node.properties.href);
  }

  if ("children" in node) {
    for (const child of node.children) {
      rewriteLinkNodes(child, rewriteHref);
    }
  }
}

function rehypeRewriteLinks(rewriteHref: (href: string) => string): Plugin<[], Root> {
  return function attachRewriteLinks() {
    return function transform(tree: Root) {
      rewriteLinkNodes(tree, rewriteHref);
    };
  };
}

/** Read a file from the repo root, returning null if it doesn't exist */
export function loadFile(
  relativePath: string,
  options: ContentPathOptions = {}
): string | null {
  const fullPath = resolveRepoMarkdownPath(relativePath, options);
  return fullPath ? fs.readFileSync(fullPath, "utf-8") : null;
}

/** Check if a file exists relative to repo root */
export function fileExists(
  relativePath: string,
  options: ContentPathOptions = {}
): boolean {
  return resolveRepoMarkdownPath(relativePath, options) !== null;
}

/** List subdirectories of a path relative to repo root */
export function listDirs(
  relativePath: string,
  options: ContentPathOptions = {}
): string[] {
  const fullPath = resolveRepoDirectoryPath(relativePath, options);
  if (!fullPath) return [];
  return fs
    .readdirSync(fullPath, { withFileTypes: true })
    .filter((d) => d.isDirectory() && !d.name.startsWith("."))
    .map((d) => d.name)
    .sort();
}

/** List markdown files in a directory */
export function listMarkdownFiles(
  relativePath: string,
  options: ContentPathOptions = {}
): string[] {
  const fullPath = resolveRepoDirectoryPath(relativePath, options);
  if (!fullPath) return [];
  return fs
    .readdirSync(fullPath)
    .filter((f) => f.endsWith(".md") && !f.startsWith("."))
    .sort();
}

function withTokenColor(
  theme: typeof githubLight,
  scope: string,
  originalColor: string,
  accessibleColor: string
) {
  return {
    ...theme,
    tokenColors: (theme.tokenColors ?? []).map((token) =>
      token.scope?.includes(scope) && token.settings.foreground === originalColor
        ? { ...token, settings: { ...token.settings, foreground: accessibleColor } }
        : token
    ),
  };
}

const HIGHLIGHT_THEMES = {
  // Keep GitHub's palettes; only repair the orange variable and muted comment
  // colors that fall below 4.5:1 on their respective editor backgrounds.
  light: withTokenColor(githubLight, "variable", "#e36209", "#b54708"),
  dark: withTokenColor(githubDark, "comment", "#6a737d", "#959da5"),
} as const;

const HIGHLIGHT_SANITIZE_SCHEMA: SanitizeSchema = {
  ...defaultSchema,
  tagNames: [
    ...(defaultSchema.tagNames ?? []),
    "figure",
    "figcaption",
    "mark",
  ],
  attributes: {
    ...defaultSchema.attributes,
    figure: [...(defaultSchema.attributes?.figure ?? []), "data*"],
    figcaption: [...(defaultSchema.attributes?.figcaption ?? []), "data*"],
    div: [...(defaultSchema.attributes?.div ?? []), "data*"],
    pre: [...(defaultSchema.attributes?.pre ?? []), "data*", "style"],
    code: [...(defaultSchema.attributes?.code ?? []), "data*", "style"],
    span: [...(defaultSchema.attributes?.span ?? []), "data*", "style"],
    mark: [...(defaultSchema.attributes?.mark ?? []), "data*"],
  },
};


type MdastNode = { type: string; value?: string; children?: MdastNode[] };

/** Plain words left once TeX commands and \text{...} groups are removed. */
function plainWords(value: string): string[] {
  return (
    value
      .replace(/\\text(?:bf|it|rm|sf|tt)?\{[^}]*\}/g, " ")
      .replace(/\\[A-Za-z]+/g, " ")
      .match(/[A-Za-z]{3,}/g) ?? []
  );
}

/**
 * True when a "$...$" pair is prose between two prices ("costs $5 and $10"),
 * not an equation. Equations keep words inside \text{} or as TeX commands.
 * Prose starts with a digit and holds a plain word, holds two plain words
 * separated by spaces, or has no letters or digits at all.
 */
export function looksLikeCurrencyProse(value: string): boolean {
  // "$___/$___": a blank placeholder between two prices has nothing to typeset.
  if (!/[A-Za-z0-9\\]/.test(value)) return true;
  // Digit-led: math unless it reads as the gap between two prices.
  if (/^\s*[0-9]/.test(value)) {
    // Any backslash escape (\frac, \%, \text) or ^ _ { } is equation content.
    if (/\\.|[\^_{}]/.test(value)) return false;
    // An unfinished expression ("100 / 4 = ", "100,") before a price is prose.
    if (/[=+*/<>,;:-]\s*$/.test(value)) return true;
    // Plain words ("495.00 is ", "50 vehicle ...") are prose between two prices.
    if (plainWords(value).length > 0) return true;
    // A closing "$" follows math directly; trailing space means it was the
    // opening "$" of the next price.
    return /\s$/.test(value);
  }
  const words = plainWords(value);
  if (words.length === 0) return false;
  return /[A-Za-z]{3,}\s+[A-Za-z]{3,}/.test(
    value.replace(/\\text(?:bf|it|rm|sf|tt)?\{[^}]*\}/g, " ").replace(/\\[A-Za-z]+/g, " ")
  );
}

/** Put a currency-looking inline-math node back as the text it came from. */
function remarkMathCurrencyGuard() {
  return function transform(tree: MdastNode) {
    const walk = (node: MdastNode) => {
      if (!node.children) return;
      node.children = node.children.map((child) => {
        if (child.type === "inlineMath" && typeof child.value === "string") {
          if (looksLikeCurrencyProse(child.value)) {
            return { type: "text", value: `$${child.value}$` };
          }
        }
        walk(child);
        return child;
      });
    };
    walk(tree);
  };
}

const KATEX_OPTIONS: KatexOptions = { strict: "ignore", trust: false };

const preservedMermaidClasses = new WeakMap<Element, Properties["className"]>();

function visitElements(node: Root | RootContent, visitor: (element: Element) => void) {
  if (isElement(node)) {
    visitor(node);
  }
  if ("children" in node) {
    for (const child of node.children) {
      visitElements(child, visitor);
    }
  }
}

function rehypeSkipMermaidBefore(): Plugin<[], Root> {
  return function attachSkipMermaidBefore() {
    return function transform(tree: Root) {
      visitElements(tree, (element) => {
        if (element.tagName !== "pre" || element.children.length !== 1) return;
        const code = element.children[0];
        if (!isElement(code) || code.tagName !== "code") return;
        const className = code.properties?.className;
        if (Array.isArray(className) && className.includes("language-mermaid")) {
          preservedMermaidClasses.set(code, className);
          code.properties.className = undefined;
        }
      });
    };
  };
}

function rehypeRestoreMermaidAfter(): Plugin<[], Root> {
  return function attachRestoreMermaidAfter() {
    return function transform(tree: Root) {
      visitElements(tree, (element) => {
        if (element.tagName !== "code") return;
        const saved = preservedMermaidClasses.get(element);
        if (saved !== undefined) {
          element.properties = element.properties ?? {};
          element.properties.className = saved;
          preservedMermaidClasses.delete(element);
        }
      });
    };
  };
}

/** Parse markdown to sanitized HTML string.
 *  Uses rehype-sanitize to prevent XSS — critical because the output
 *  is rendered downstream via dangerouslySetInnerHTML. */
export async function renderMarkdown(
  content: string,
  options: RenderMarkdownOptions = {}
): Promise<{ html: string; frontmatter: Record<string, unknown> }> {
  const { data, content: md } = matter(content);
  const processor = unified()
    .use(remarkParse)
    .use(remarkGfm)
    .use(remarkMath)
    .use(remarkMathCurrencyGuard)
    .use(remarkRehype);

  if (options.rewriteHref) {
    processor.use(rehypeRewriteLinks(options.rewriteHref));
  }

  const result = await processor
    .use(rehypeSkipMermaidBefore())
    .use(rehypePrettyCode, { theme: HIGHLIGHT_THEMES })
    .use(rehypeRestoreMermaidAfter())
    .use(rehypeSanitize, HIGHLIGHT_SANITIZE_SCHEMA)
    // KaTeX runs after the sanitizer on purpose: it only reads the sanitized math
    // source and writes its own fixed markup (trust is off, a bad formula renders as red source text).
    .use(rehypeKatex, KATEX_OPTIONS)
    .use(rehypeStringify)
    .process(md);
  return { html: result.toString(), frontmatter: data };
}

/** Extract first H1 heading from markdown content */
export function extractTitle(content: string): string | null {
  const match = content.match(/^#\s+(.+)$/m);
  return match ? match[1].trim() : null;
}
