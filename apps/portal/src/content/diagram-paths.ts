import { slugToTitle } from "@/lib/slug-title";
import path from "path";

/** Markdown links to Mermaid files: `[text](../diagrams/flow.mmd)` or with a `#fragment`. */
const MMD_LINK = /\]\(\s*<?([^)\s>]+?\.mmd)(?:#[^)\s>]*)?>?\s*\)/gi;

/**
 * Repo path of a `.mmd` link, resolved against the Markdown file that holds it.
 * Null for external links, absolute URLs, paths that leave the repo and anything
 * that is not a `.mmd` file.
 */
export function resolveMmdPath(sourceMarkdownFile: string, href: string): string | null {
  const pathname = href.split(/[?#]/)[0];
  if (!pathname || !/\.mmd$/i.test(pathname)) return null;
  if (/^(?:[a-z][a-z0-9+.-]*:|\/\/)/i.test(pathname)) return null;
  
  const raw = pathname.startsWith("/")
    ? pathname.slice(1)
    : path.posix.join(path.posix.dirname(sourceMarkdownFile), pathname);
  const normalized = path.posix.normalize(raw);
  if (normalized.startsWith("../") || normalized === ".." || path.posix.isAbsolute(normalized)) return null;
  return normalized;
}

/** `.mmd` repo paths linked from one Markdown document, in order, without repeats. */
export function extractMmdPaths(markdown: string, sourceMarkdownFile: string): string[] {
  const found: string[] = [];
  const pattern = new RegExp(MMD_LINK.source, MMD_LINK.flags);
  let match: RegExpExecArray | null;
  while ((match = pattern.exec(markdown)) !== null) {
    const resolved = resolveMmdPath(sourceMarkdownFile, match[1]);
    if (resolved && !found.includes(resolved)) found.push(resolved);
  }
  return found;
}

/** Stable element id for a diagram: its repo path without the extension. */
export function diagramId(repoPath: string): string {
  return `diagram-${repoPath
    .replace(/\.mmd$/i, "")
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, "-")
    .replace(/^-+|-+$/g, "")}`;
}

/** "gpu-cluster_topology.mmd" -> "GPU Cluster Topology" (same casing as page titles). */
export function diagramTitle(repoPath: string): string {
  const base = path.posix.basename(repoPath).replace(/\.mmd$/i, "");
  return slugToTitle(base.split(/[-_\s]+/).filter(Boolean).join("-"));
}
