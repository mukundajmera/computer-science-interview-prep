/**
 * Card position helpers for the flashcard viewer. The position always stays
 * inside the list: moving next from the last card keeps the last card, and a
 * position left over from a longer list is clamped to the last card.
 */
export function clampIndex(index: number, count: number): number {
  if (count <= 0) return 0;
  return Math.min(Math.max(index, 0), count - 1);
}

export function nextIndex(index: number, count: number): number {
  return clampIndex(index + 1, count);
}

/**
 * Position after grading a card. In due-only mode a graded card that left the
 * list (new count is lower) frees its slot: the next card shifts in, so the
 * position stays, clamped to the shorter list. Otherwise the position advances
 * one card and stops at the last.
 */
export function indexAfterGrade(
  index: number,
  dueOnly: boolean,
  oldCount: number,
  newCount: number
): number {
  if (dueOnly && newCount < oldCount) return clampIndex(index, newCount);
  return nextIndex(index, newCount);
}
