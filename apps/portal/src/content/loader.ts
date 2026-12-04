import fs from "fs";
import matter from "gray-matter";
import remarkGfm from "remark-gfm";
import rehypePrettyCode from "rehype-pretty-code";
import rehypeSanitize, { defaultSchema } from "rehype-sanitize";
import type { Options as SanitizeSchema } from "rehype-sanitize";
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

const HIGHLIGHT_THEMES = {
  light: "github-light",
  dark: "github-dark",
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
    .use(remarkRehype);

  if (options.rewriteHref) {
    processor.use(rehypeRewriteLinks(options.rewriteHref));
  }

  const result = await processor
    .use(rehypeSkipMermaidBefore())
    .use(rehypePrettyCode, { theme: HIGHLIGHT_THEMES })
    .use(rehypeRestoreMermaidAfter())
    .use(rehypeSanitize, HIGHLIGHT_SANITIZE_SCHEMA)
    .use(rehypeStringify)
    .process(md);
  return { html: result.toString(), frontmatter: data };
}

/** Extract first H1 heading from markdown content */
export function extractTitle(content: string): string | null {
  const match = content.match(/^#\s+(.+)$/m);
  return match ? match[1].trim() : null;
}
