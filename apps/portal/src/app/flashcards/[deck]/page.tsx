import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { getCachedDeck, getCachedDecks, getAllDecks } from "@/content/flashcards";
import { deckNav } from "@/content/deck-nav";
import { SiblingNav } from "@/components/content/SiblingNav";
import { renderMarkdown } from "@/content/loader";
import { FlashcardViewer } from "./FlashcardViewer";
import { pageMetadata } from "@/lib/page-metadata";
import { flashcardDeckMeta } from "@/lib/route-titles";
import { DifficultyBadge } from "@/components/content/DifficultyBadge";

export async function generateStaticParams() {
  const decks = getAllDecks();
  return decks.map(deck => ({ deck: deck.id }));
}

export function generateMetadata({ params }: { params: { deck: string } }): Metadata {
  const deck = getCachedDeck(params.deck);
  if (!deck) return {};
  return pageMetadata(`/flashcards/${params.deck}`, flashcardDeckMeta(deck.title));
}


export default async function DeckPage({ params }: { params: { deck: string } }) {
  const deckData = getCachedDeck(params.deck);
  if (!deckData) {
    notFound();
  }

  // Pre-render markdown for all cards in this deck on the server
  const renderedCards = await Promise.all(deckData.cards.map(async card => {
    const frontHtml = (await renderMarkdown(card.front)).html;
    const backHtml = (await renderMarkdown(card.back)).html;
    return {
      ...card,
      frontHtml,
      backHtml
    };
  }));

  const nav = deckNav(getCachedDecks(), deckData.id);

  return (
    <div data-pagefind-body="" className="max-w-4xl mx-auto py-8 px-4 sm:px-6 lg:px-8 min-h-[calc(100vh-64px)] flex flex-col">
      <div className="mb-4 flex justify-between items-center">
        <div>
          <h1 className="text-2xl font-bold text-gray-900 dark:text-gray-100">{deckData.title}</h1>
          <p className="text-sm text-gray-500 dark:text-gray-400">{deckData.cardCount} cards • {deckData.category}</p>
          <p className="mt-2 max-w-2xl text-sm text-gray-600 dark:text-gray-400">{deckData.description}</p>
          <DifficultyBadge difficulty={deckData.difficulty} />
        </div>
      </div>
      
      <div className="flex-1 flex flex-col min-h-0">
        <FlashcardViewer deckId={deckData.id} cards={renderedCards} />
      </div>
      <SiblingNav
        kind="deck"
        prev={nav.prev}
        next={nav.next}
        backHref="/flashcards"
        backLabel="All decks"
      />
    </div>
  );
}
