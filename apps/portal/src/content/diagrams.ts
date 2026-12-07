import fs from "fs";
import path from "path";
import { loadFile } from "./loader";
import { REPO_ROOT } from "./safe-content";
import { isBlockedBySourceProvenance } from "./source-provenance";
import { diagramId, diagramTitle, extractMmdPaths } from "./diagram-paths";

export interface Diagram {
  id: string;
  title: string;
  /** Repo path of the .mmd file. */
  path: string;
  source: string;
}

export interface PageDiagrams {
  diagrams: Diagram[];
  /** Repo paths shown on the page; links to these become `#diagram-...` anchors. */
  paths: ReadonlySet<string>;
}

const DIAGRAM_ROOTS = new Set([
  "01-design-patterns",
  "02-lld-projects",
  "03-hld-concepts",
  "04-hld-projects",
  "05-coding-problems",
  "06-genai-systems",
  "case-studies",
  "diagrams",
]);

/** Read one .mmd file inside the repo's content roots; null when it is missing, empty or blocked. */
function readDiagram(repoPath: string): Diagram | null {
  const [root] = repoPath.split("/");
  if (!DIAGRAM_ROOTS.has(root) || isBlockedBySourceProvenance(repoPath)) return null;
  const full = path.join(REPO_ROOT, repoPath);
  const rel = path.relative(REPO_ROOT, full);
  if (rel.startsWith("..") || path.isAbsolute(rel)) return null;
  if (!fs.existsSync(full) || !fs.statSync(full).isFile()) return null;
  const source = fs.readFileSync(full, "utf-8");
  if (!source.trim()) return null;
  return { id: diagramId(repoPath), title: diagramTitle(repoPath), path: repoPath, source };
}

/**
 * Diagrams for one article: every `.mmd` in `<folder>/diagrams` and in `extra.dirs` (by name), `extra.files`, then every
 * `.mmd` its documents link to (in link order, shared diagrams included). A diagram
 * appears once even when it is both.
 */
export function loadPageDiagrams(
  folder: string,
  docPaths: readonly (string | null)[],
  extra: { dirs?: readonly string[]; files?: readonly string[] } = {}
): PageDiagrams {
  const ordered: string[] = [];
  const add = (p: string) => {
    if (!ordered.includes(p)) ordered.push(p);
  };
  for (const rel of [`${folder}/diagrams`, ...(extra.dirs ?? [])]) {
    const dir = path.join(REPO_ROOT, rel);
    if (fs.existsSync(dir) && fs.statSync(dir).isDirectory()) {
      fs.readdirSync(dir)
        .filter((f) => f.toLowerCase().endsWith(".mmd"))
        .sort()
        .forEach((f) => add(`${rel}/${f}`));
    }
  }
  (extra.files ?? []).forEach(add);
  for (const doc of docPaths) {
    if (!doc) continue;
    const raw = loadFile(doc);
    if (raw) extractMmdPaths(raw, doc).forEach(add);
  }
  const diagrams = ordered.map(readDiagram).filter((d): d is Diagram => d !== null);
  return { diagrams, paths: new Set(diagrams.map((d) => d.path)) };
}
