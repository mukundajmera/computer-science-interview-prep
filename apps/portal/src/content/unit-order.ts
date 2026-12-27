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
  groupOf: (item: T) => string = () => "",
  /** Optional editorial rank: breaks ties between pages of the same level, before the incoming order. */
  rankOf: (item: T) => number = () => 0,
  /** When true the curated rank comes before level, so a prerequisite may sit before an easier page. */
  rankFirst = false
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
      (a, b) => {
        const byLevel = LEVEL_RANK[a.item.difficulty] - LEVEL_RANK[b.item.difficulty];
        const byRank = rankOf(a.item) - rankOf(b.item);
        return (rankFirst ? byRank || byLevel : byLevel || byRank) || a.index - b.index;
      }
    );
    for (const entry of bucket) ordered.push(entry.item);
  }
  return ordered;
}

/**
 * Explicit prerequisite order for one section. Keys named in `order` come first,
 * in that order. Keys not named keep their incoming order after them. A key that
 * is named but absent from `items` is an error, so a renamed folder cannot
 * silently drop out of the list.
 */
export function orderExplicit<T>(
  items: readonly T[],
  keyOf: (item: T) => string,
  order: readonly string[]
): T[] {
  const present = new Set(items.map(keyOf));
  for (const key of order) {
    if (!present.has(key)) throw new Error(`unit-order: "${key}" is not in this section`);
  }
  if (new Set(order).size !== order.length) throw new Error("unit-order: duplicate key in order");
  const rank = new Map(order.map((key, index) => [key, index] as const));
  const named = items
    .filter((item) => rank.has(keyOf(item)))
    .sort((a, b) => (rank.get(keyOf(a)) as number) - (rank.get(keyOf(b)) as number));
  return [...named, ...items.filter((item) => !rank.has(keyOf(item)))];
}
