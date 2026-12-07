/**
 * Previous and next item in a flat list, found by a key. The list is the order
 * the section's own index page shows, so the page neighbours and the index agree.
 * An unknown key has no neighbours.
 */
export interface Neighbors<T> {
  prev: T | null;
  next: T | null;
}

export function neighborsOf<T>(items: readonly T[], isCurrent: (item: T) => boolean): Neighbors<T> {
  const position = items.findIndex(isCurrent);
  if (position < 0) return { prev: null, next: null };
  return {
    prev: position > 0 ? items[position - 1] : null,
    next: position < items.length - 1 ? items[position + 1] : null,
  };
}
