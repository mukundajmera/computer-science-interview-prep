export interface SearchKeyEvent {
  key: string;
  ctrlKey?: boolean;
  metaKey?: boolean;
  altKey?: boolean;
}

export type SearchKeyAction =
  | "toggle"
  | "close"
  | "next"
  | "prev"
  | "select"
  | "none";

/** Maps a keyboard event-like object to a search dialog action. */
export function getSearchKeyAction(event: SearchKeyEvent): SearchKeyAction {
  if (
    (event.ctrlKey || event.metaKey) &&
    !event.altKey &&
    event.key.toLowerCase() === "k"
  ) {
    return "toggle";
  }

  if (event.ctrlKey || event.metaKey || event.altKey) {
    return "none";
  }

  switch (event.key) {
    case "Escape":
      return "close";
    case "ArrowDown":
      return "next";
    case "ArrowUp":
      return "prev";
    case "Enter":
      return "select";
    default:
      return "none";
  }
}

/** Moves the active result index forward or backward with wrap-around. */
export function moveActiveResultIndex(
  currentIndex: number,
  delta: 1 | -1,
  resultCount: number
): number {
  if (resultCount <= 0) return -1;
  if (currentIndex < 0 || currentIndex >= resultCount) {
    return delta > 0 ? 0 : resultCount - 1;
  }
  return (currentIndex + delta + resultCount) % resultCount;
}
