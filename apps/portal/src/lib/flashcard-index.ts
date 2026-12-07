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
