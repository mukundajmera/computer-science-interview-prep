import fs from "fs";
import path from "path";
import { REPO_ROOT, resolveRepoDirectoryPath } from "./safe-content";
import { isBlockedBySourceProvenance } from "./source-provenance";

export interface CodeFile {
  /** Path inside its group, e.g. "InMemoryStore.java" or "v1_basic/StoreTest.java". */
  name: string;
  code: string;
}

export interface CodeGroup {
  id: string;
  label: string;
  files: CodeFile[];
}

export interface CodeLanguage {
  id: "java" | "python";
  label: string;
  groups: CodeGroup[];
}

export const CODE_LANGUAGES = [
  { id: "java", label: "Java", ext: ".java" },
  { id: "python", label: "Python", ext: ".py" },
] as const;

/** "v1-basic" -> "v1 basic", "tests" -> "Tests". */
export function groupLabel(id: string): string {
  if (id === "tests") return "Tests";
  if (id === "examples") return "Examples";
  const m = id.match(/^(v\d+)[-_](.+)$/);
  if (m) return `${m[1]} ${m[2].replace(/[-_]/g, " ")}`;
  return id;
}

function groupRank(id: string): number {
  const m = id.match(/^v(\d+)/);
  if (m) return Number(m[1]);
  return id === "tests" ? 1000 : 500;
}

const SUBGROUP_RE = /^(?:v\d.*|main|tests?)$/;

function isUnwrappedRoot(root: string, unwrapExamples: boolean): boolean {
  return root === "src" || (unwrapExamples && root === "examples");
}

/**
 * Group files (paths relative to the language folder) by their first folder:
 * versions first in numeric order, other folders next, tests last. Files under
 * `src/<subgroup>/...` (or `examples/<subgroup>/...` when there is no other
 * group) unwrap one level when `<subgroup>` is a version, `main`, or `test(s)`.
 * Files that sit directly in the language folder form a group called "Source".
 * Empty files (such as an empty __init__.py) are dropped, and empty groups
 * never appear.
 */
export function groupCodeFiles(
  files: readonly { path: string; code: string }[],
  options?: { unwrapExamples?: boolean },
): CodeGroup[] {
  const nonEmpty = files.filter((f) => f.code.trim().length > 0);
  const unwrapExamples =
    options?.unwrapExamples ??
    !nonEmpty.some((f) => f.path.split("/").filter(Boolean)[0] !== "examples");
  const groups = new Map<string, CodeFile[]>();
  for (const f of nonEmpty) {
    const parts = f.path.split("/").filter(Boolean);
    const unwrap = parts.length > 2 && isUnwrappedRoot(parts[0], unwrapExamples) && SUBGROUP_RE.test(parts[1]);
    const id = unwrap ? parts[1] : parts.length > 1 ? parts[0] : "source";
    const name = unwrap ? parts.slice(2).join("/") : parts.length > 1 ? parts.slice(1).join("/") : parts[0];
    if (!groups.has(id)) groups.set(id, []);
    groups.get(id)!.push({ name, code: f.code });
  }
  return Array.from(groups.entries())
    .sort(([a], [b]) => groupRank(a) - groupRank(b) || (a < b ? -1 : a > b ? 1 : 0))
    .map(([id, list]) => ({
      id,
      label: id === "source" ? "Source" : groupLabel(id),
      files: list.sort((x, y) => (x.name < y.name ? -1 : x.name > y.name ? 1 : 0)),
    }));
}

function walk(dir: string, rel: string, ext: string, out: { path: string; code: string }[]) {
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    if (entry.name.startsWith(".") || entry.name === "__pycache__") continue;
    const abs = path.join(dir, entry.name);
    const r = rel ? `${rel}/${entry.name}` : entry.name;
    if (entry.isDirectory()) walk(abs, r, ext, out);
    else if (entry.isFile() && entry.name.endsWith(ext)) {
      out.push({ path: r, code: fs.readFileSync(abs, "utf-8") });
    }
  }
}

/**
 * Read the Java and Python source of one content folder (`<folder>/java`,
 * `<folder>/python`). Languages with no files are left out; files blocked by
 * source provenance are skipped.
 */
export function loadCodeBundle(folder: string): CodeLanguage[] {
  const perLang = CODE_LANGUAGES.map((lang) => {
    const rel = `${folder}/${lang.id}`;
    const files: { path: string; code: string }[] = [];
    if (resolveRepoDirectoryPath(rel)) walk(path.join(REPO_ROOT, rel), "", lang.ext, files);
    const allowed = files.filter((f) => !isBlockedBySourceProvenance(`${rel}/${f.path}`));
    // `<folder>/examples/<lang>` holds runnable examples; they become one more group, "examples".
    const exRel = `${folder}/examples/${lang.id}`;
    if (resolveRepoDirectoryPath(exRel)) {
      const ex: { path: string; code: string }[] = [];
      walk(path.join(REPO_ROOT, exRel), "", lang.ext, ex);
      for (const f of ex) {
        if (!isBlockedBySourceProvenance(`${exRel}/${f.path}`)) allowed.push({ path: `examples/${f.path}`, code: f.code });
      }
    }
    return { lang, allowed };
  });
  const projectHasOtherGroup = perLang.some(({ allowed }) =>
    allowed.some((f) => f.code.trim().length > 0 && f.path.split("/").filter(Boolean)[0] !== "examples"),
  );
  const result: CodeLanguage[] = [];
  for (const { lang, allowed } of perLang) {
    const groups = groupCodeFiles(allowed, { unwrapExamples: !projectHasOtherGroup });
    if (groups.length > 0) result.push({ id: lang.id, label: lang.label, groups });
  }
  return result;
}
