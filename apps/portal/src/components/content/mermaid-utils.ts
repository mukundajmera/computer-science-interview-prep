/**
 * Pure helper utilities for client-side Mermaid diagram rendering (SITE-05).
 *
 * Kept dependency-free so unit tests can transpile and exercise block detection,
 * theme selection, and error-fallback behavior directly under Node.
 */

export const MERMAID_CODE_SELECTOR = "code.language-mermaid";
export const MERMAID_CONTAINER_ATTR = "data-mermaid-diagram";
export const MERMAID_SOURCE_ATTR = "data-mermaid-source";
export const MERMAID_NOTICE_ATTR = "data-mermaid-notice";
export const MERMAID_FALLBACK_NOTICE =
  "Diagram could not be rendered; showing source.";

export type MermaidTheme = "dark" | "default";

export interface ClassListLike {
  contains(token: string): boolean;
}

export interface MermaidRenderResult {
  svg: string;
  bindFunctions?: (element: Element) => void;
}

export interface MermaidRendererApi {
  render(id: string, text: string): Promise<MermaidRenderResult>;
}

export type MermaidBlockRenderResult =
  | {
      ok: true;
      svg: string;
      source: string;
      bindFunctions?: (element: Element) => void;
    }
  | {
      ok: false;
      source: string;
      notice: string;
      error: string;
    };

export interface DetectedMermaidBlock {
  source: string;
}

const NAMED_ENTITIES: Record<string, string> = {
  amp: "&",
  lt: "<",
  gt: ">",
  quot: '"',
  apos: "'",
  nbsp: " ",
};

const PRE_CODE_PATTERN =
  /<pre(?:\s[^>]*)?>\s*<code\b([^>]*)>([\s\S]*?)<\/code>\s*<\/pre>/gi;

const CLASS_ATTR_PATTERN = /\bclass\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s>]+))/i;

/** Decodes common HTML entities emitted by rehype-stringify inside code blocks. */
export function decodeHtmlEntities(text: string): string {
  return text.replace(
    /&(#x[0-9a-fA-F]+|#\d+|[a-zA-Z]+);/g,
    (full, body: string) => {
      if (body.startsWith("#x") || body.startsWith("#X")) {
        const codePoint = Number.parseInt(body.slice(2), 16);
        return Number.isFinite(codePoint) && codePoint >= 0 && codePoint <= 0x10ffff
          ? String.fromCodePoint(codePoint)
          : full;
      }
      if (body.startsWith("#")) {
        const codePoint = Number.parseInt(body.slice(1), 10);
        return Number.isFinite(codePoint) && codePoint >= 0 && codePoint <= 0x10ffff
          ? String.fromCodePoint(codePoint)
          : full;
      }
      return NAMED_ENTITIES[body] ?? full;
    }
  );
}

function hasLanguageMermaidClass(attributes: string): boolean {
  const match = attributes.match(CLASS_ATTR_PATTERN);
  if (!match) return false;
  const classValue = match[1] ?? match[2] ?? match[3] ?? "";
  return classValue.trim().split(/\s+/).includes("language-mermaid");
}

/**
 * Finds fenced Mermaid blocks (`<pre><code class="language-mermaid">...</code></pre>`)
 * inside build-time rendered HTML and returns their decoded diagram sources.
 */
export function findMermaidBlocks(html: string): DetectedMermaidBlock[] {
  const blocks: DetectedMermaidBlock[] = [];
  PRE_CODE_PATTERN.lastIndex = 0;

  for (const match of Array.from(html.matchAll(PRE_CODE_PATTERN))) {
    const attributes = match[1] ?? "";
    if (!hasLanguageMermaidClass(attributes)) continue;
    const rawBody = match[2] ?? "";
    blocks.push({
      source: decodeHtmlEntities(rawBody).trim(),
    });
  }

  return blocks;
}

/** Returns true if rendered HTML contains at least one Mermaid block. */
export function hasMermaidBlocks(html: string): boolean {
  return findMermaidBlocks(html).length > 0;
}

/**
 * Mermaid's block-beta layout runs JSON.stringify over d3 selections for its
 * debug log, and those hold `<html>`. React hangs a circular fiber graph on that
 * element, so every block diagram would throw. A non-enumerable `toJSON` keeps
 * the element out of serialisation.
 */
export function excludeFromJson(element: object): void {
  if ("toJSON" in element) return;
  Object.defineProperty(element, "toJSON", {
    configurable: true,
    value: () => null,
  });
}

/** Picks Mermaid's theme from the `<html>` class list or class string. */
export function pickMermaidTheme(
  classSource: string | ClassListLike | null | undefined
): MermaidTheme {
  if (typeof classSource === "string") {
    return classSource.trim().split(/\s+/).includes("dark")
      ? "dark"
      : "default";
  }
  if (classSource && typeof classSource.contains === "function") {
    return classSource.contains("dark") ? "dark" : "default";
  }
  return "default";
}

/**
 * Renders one Mermaid diagram source through the provided renderer API,
 * preserving the original source and returning a user-facing notice on error.
 */
export async function renderMermaidSource(
  api: MermaidRendererApi,
  id: string,
  source: string
): Promise<MermaidBlockRenderResult> {
  const trimmed = source.trim();
  if (!trimmed) {
    return {
      ok: false,
      source,
      notice: MERMAID_FALLBACK_NOTICE,
      error: "Empty diagram source",
    };
  }

  try {
    const rendered = await api.render(id, trimmed);
    if (
      !rendered ||
      typeof rendered.svg !== "string" ||
      !rendered.svg.includes("<svg")
    ) {
      return {
        ok: false,
        source,
        notice: MERMAID_FALLBACK_NOTICE,
        error: "Renderer did not return an SVG element",
      };
    }

    return {
      ok: true,
      svg: rendered.svg,
      source,
      bindFunctions: rendered.bindFunctions,
    };
  } catch (err) {
    return {
      ok: false,
      source,
      notice: MERMAID_FALLBACK_NOTICE,
      error: err instanceof Error ? err.message : String(err),
    };
  }
}
