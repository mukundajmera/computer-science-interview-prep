/**
 * Draft detection for portal pages (SITE-18).
 *
 * A page is a draft when its main document is a stub:
 *   - fewer than 25 non-blank lines, or
 *   - the whole body (frontmatter and the leading H1 aside) is only a
 *     "coming soon" marker (🔜 or the words "Coming Soon").
 *
 * Pure functions, no filesystem access: callers pass the document text.
 */

export const DRAFT_MIN_NON_BLANK_LINES = 25;

const MARKER = /🔜|coming soon/i;

/** Count lines that contain anything other than whitespace */
export function countNonBlankLines(text: string): number {
  return text.split(/\r?\n/).filter((line) => line.trim().length > 0).length;
}

/** Strip a leading YAML frontmatter block, returning the body */
function stripFrontmatter(text: string): string {
  const lines = text.split(/\r?\n/);
  if (lines.length === 0 || lines[0].trim() !== "---") return text;
  for (let i = 1; i < lines.length; i++) {
    if (lines[i].trim() === "---") return lines.slice(i + 1).join("\n");
  }
  return text;
}

/** True when the document is a stub page */
export function isDraftContent(markdown: string): boolean {
  if (countNonBlankLines(markdown) < DRAFT_MIN_NON_BLANK_LINES) return true;

  const bodyLines = stripFrontmatter(markdown)
    .split(/\r?\n/)
    .map((line) => line.trim())
    .filter((line) => line.length > 0);

  // Ignore the leading H1 when judging "marker as its only content"
  const contentLines = bodyLines.filter(
    (line, index) => !(index === 0 && line.startsWith("# "))
  );

  return (
    contentLines.length > 0 && contentLines.every((line) => MARKER.test(line))
  );
}

/** Structural flag attached to registry items whose main document is a draft */
export interface DraftFlag {
  draft?: boolean;
}

/** Type guard for the draft flag on a registry item */
export function isDraftItem(item: { href: string } & DraftFlag): boolean {
  return item.draft === true;
}
