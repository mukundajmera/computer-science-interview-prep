import { neighborsOf } from "./neighbors";

export interface DeckNavDeck {
  id: string;
  title: string;
}

export interface DeckNavLink {
  href: string;
  title: string;
}

/**
 * Previous and next flashcard deck, in the order of the deck list (the
 * curriculum order the decks page shows). The first deck has no previous and
 * the last has no next. An unknown id has no neighbours.
 */
export function deckNav(
  decks: readonly DeckNavDeck[],
  id: string
): { prev: DeckNavLink | null; next: DeckNavLink | null } {
  const { prev, next } = neighborsOf(decks, (d) => d.id === id);
  const link = (d: DeckNavDeck): DeckNavLink => ({ href: `/flashcards/${d.id}`, title: d.title });
  return { prev: prev && link(prev), next: next && link(next) };
}
