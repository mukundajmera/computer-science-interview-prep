import type { Difficulty } from "./types";

const LEVEL_RANK: Readonly<Record<Difficulty, number>> = {
  beginner: 0,
  intermediate: 1,
  advanced: 2,
};

/**
 * Learning order for one section: beginner pages first, then intermediate, then
 * advanced (docs/backlog/site-audit/LEVEL-RUBRIC.md, "Ordering inside a
 * section"). Pages of the same level keep the order they came in, which is the
 * folder-name order the loader produces. Items that share a group key (theory
 * topic area, pattern category) stay together, in the order their group first
 * appears, and are ordered by level inside the group.
 */
export function orderByLevel<T extends { difficulty: Difficulty }>(
  items: readonly T[],
  groupOf: (item: T) => string = () => ""
): T[] {
  const groups: string[] = [];
  const byGroup = new Map<string, T[]>();
  for (const item of items) {
    const group = groupOf(item);
    let bucket = byGroup.get(group);
    if (!bucket) {
      bucket = [];
      byGroup.set(group, bucket);
      groups.push(group);
    }
    bucket.push(item);
  }
  const ordered: T[] = [];
  for (const group of groups) {
    const bucket = (byGroup.get(group) ?? []).map((item, index) => ({ item, index }));
    bucket.sort(
      (a, b) =>
        LEVEL_RANK[a.item.difficulty] - LEVEL_RANK[b.item.difficulty] || a.index - b.index
    );
    for (const entry of bucket) ordered.push(entry.item);
  }
  return ordered;
}
