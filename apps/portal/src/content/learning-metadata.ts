/**
 * Optional learning metadata for portal content pages.
 *
 * Pages may carry a small YAML frontmatter block with any of:
 *   minutes: <int>            estimated reading time
 *   difficulty: 1 | 2 | 3     1 = beginner, 2 = intermediate, 3 = advanced
 *   prerequisites:            repo-relative markdown paths to read first
 *   tags:                     free-form topic labels
 *
 * The schema is documented in resources/LEARNING-METADATA.md.
 * Pages without frontmatter parse to null and keep today's behavior.
 *
 * This is a hand-written parser for exactly the subset above; it does not
 * use a yaml package and deliberately ignores keys it does not know.
 */

export interface LearningMetadata {
  minutes?: number;
  difficulty?: 1 | 2 | 3;
  prerequisites?: string[];
  tags?: string[];
}

const KNOWN_KEYS = new Set(["minutes", "difficulty", "prerequisites", "tags"]);
const LIST_KEYS = new Set(["prerequisites", "tags"]);

/** Parse an inline list like `[a, b]` into items */
function parseInlineList(value: string): string[] {
  const inner = value.trim().replace(/^\[/, "").replace(/\]$/, "");
  return inner
    .split(",")
    .map((item) => item.trim())
    .filter((item) => item.length > 0);
}

/**
 * Extract learning metadata from a markdown document's frontmatter.
 * Returns null when the document has no frontmatter block or the block
 * carries none of the learning keys.
 */
export function parseLearningFrontmatter(
  markdown: string
): LearningMetadata | null {
  const lines = markdown.split(/\r?\n/);
  if (lines.length === 0 || lines[0].trim() !== "---") return null;

  let end = -1;
  for (let i = 1; i < lines.length; i++) {
    if (lines[i].trim() === "---") {
      end = i;
      break;
    }
  }
  if (end === -1) return null;

  const meta: LearningMetadata = {};
  let found = false;
  let currentListKey: "prerequisites" | "tags" | null = null;

  for (let i = 1; i < end; i++) {
    const line = lines[i];

    const listItem = line.match(/^\s+-\s+(.+)$/);
    if (listItem && currentListKey) {
      (meta[currentListKey] as string[]).push(listItem[1].trim());
      continue;
    }

    const kv = line.match(/^([A-Za-z_][A-Za-z0-9_-]*):\s*(.*)$/);
    if (!kv || !KNOWN_KEYS.has(kv[1])) {
      currentListKey = null;
      continue;
    }

    const key = kv[1];
    const value = kv[2].trim();
    found = true;

    if (key === "minutes") {
      const n = Number.parseInt(value, 10);
      if (!Number.isNaN(n) && n > 0) meta.minutes = n;
      currentListKey = null;
    } else if (key === "difficulty") {
      const n = Number.parseInt(value, 10);
      if (n === 1 || n === 2 || n === 3) meta.difficulty = n;
      currentListKey = null;
    } else if (LIST_KEYS.has(key)) {
      const listKey = key as "prerequisites" | "tags";
      meta[listKey] = value === "" ? [] : parseInlineList(value);
      currentListKey = listKey;
    }
  }

  return found ? meta : null;
}
