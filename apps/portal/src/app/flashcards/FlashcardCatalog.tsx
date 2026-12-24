"use client";

import { useState, useEffect } from "react";
import Link from "next/link";
import { FlashcardDeck } from "@/content/flashcards";
import { DifficultyBadge } from "@/components/content/DifficultyBadge";
import { isDue, type CardReviewState } from "@/lib/spaced-repetition";
import { parseProgressState, STORAGE_KEY } from "@/lib/progress-schema";
import { readRecord } from "@/lib/safe-storage";

/** Due count for a deck: never-reviewed cards plus reviews due now */
function dueCountForDeck(deckId: string, cardCount: number, cards: Record<string, CardReviewState>, now: Date): number {
  const prefix = `flashcard:${deckId}:`;
  let reviewed = 0;
  let dueReviewed = 0;
  for (const [key, review] of Object.entries(cards)) {
    if (!key.startsWith(prefix)) continue;
    reviewed += 1;
    if (isDue(review, now)) dueReviewed += 1;
  }
  return Math.max(0, cardCount - reviewed) + dueReviewed;
}

export function FlashcardCatalog({ decks }: { decks: FlashcardDeck[] }) {
  const [search, setSearch] = useState("");
  const [categoryTab, setCategoryTab] = useState<string>("All");
  const [progressMap, setProgressMap] = useState<Record<string, number>>({});
  const [dueMap, setDueMap] = useState<Record<string, number>>({});

  useEffect(() => {
    const newProgressMap: Record<string, number> = {};
    for (const deck of decks) {
      const parsed = readRecord(`flashcard-progress-${deck.id}`);
      const currentCardIds = new Set(deck.cards.map(card => card.id));
      const completed = Object.entries(parsed).filter(
        ([cardId, grade]) => currentCardIds.has(cardId) && grade !== "Again"
      ).length;
      if (deck.cardCount > 0) {
        newProgressMap[deck.id] = Math.round((completed / deck.cardCount) * 100);
      }
    }
    setProgressMap(newProgressMap);

    try {
      const state = parseProgressState(localStorage.getItem(STORAGE_KEY));
      const cards = state.reviews?.cards ?? {};
      const now = new Date();
      const newDueMap: Record<string, number> = {};
      for (const deck of decks) {
        newDueMap[deck.id] = dueCountForDeck(deck.id, deck.cardCount, cards, now);
      }
      setDueMap(newDueMap);
    } catch {}
  }, [decks]);

  const categories = ["All", "HLD", "LLD", "Coding", "GenAI", "Behavioral"];

  const filteredDecks = decks.filter(deck => {
    const matchesSearch = deck.title.toLowerCase().includes(search.toLowerCase());
    const matchesCategory = categoryTab === "All" || deck.category === categoryTab;
    return matchesSearch && matchesCategory;
  });

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row gap-4 items-center justify-between">
        <input 
          type="text"
          aria-label="Search flashcards"
          placeholder="Search flashcards..." 
          className="border rounded-md px-4 py-2 w-full sm:w-64 dark:border-gray-700 dark:bg-gray-900 dark:text-gray-100 dark:placeholder:text-gray-400"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
        <div className="flex flex-wrap gap-2">
          {categories.map(cat => (
            <button 
              key={cat} 
              onClick={() => setCategoryTab(cat)}
              className={`px-3 py-1 rounded-full text-sm font-medium ${
                categoryTab === cat ? "bg-blue-600 text-white" : "bg-gray-100 text-gray-700 hover:bg-gray-200 dark:bg-gray-800 dark:text-gray-200 dark:hover:bg-gray-700"
              }`}
            >
              {cat}
            </button>
          ))}
        </div>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
        {filteredDecks.map(deck => {
          const progress = progressMap[deck.id] || 0;

          return (
            <Link key={deck.id} href={`/flashcards/${deck.id}`}>
              <div className="border rounded-lg p-5 hover:shadow-lg transition-shadow bg-white h-full flex flex-col cursor-pointer dark:border-gray-800 dark:bg-gray-900">
                <div className="flex justify-between items-start mb-2">
                  <h3 className="text-lg font-bold text-gray-900 dark:text-gray-100">{deck.title}</h3>
                  <span className="text-xs bg-gray-100 px-2 py-1 rounded-md text-gray-600 font-semibold dark:bg-gray-800 dark:text-gray-300">{deck.category}</span>
                </div>
                <div className="mt-auto pt-4 space-y-3">
                  <div className="flex justify-between items-center text-sm">
                    <span className="text-gray-500 dark:text-gray-400">{deck.cardCount} cards</span>
                    <DifficultyBadge difficulty={deck.difficulty} />
                  </div>
                  {(dueMap[deck.id] ?? 0) > 0 && (
                    <div className="text-sm text-blue-700 dark:text-blue-400 font-medium" aria-label={`${dueMap[deck.id]} cards due today`}>
                      {dueMap[deck.id]} due today
                    </div>
                  )}
                  <span className="text-gray-600 dark:text-gray-300">{progress}% learned</span>
                  {progress > 0 && (
                    <div className="w-full bg-gray-200 rounded-full h-2 dark:bg-gray-700">
                      <div className="bg-blue-600 h-2 rounded-full" style={{ width: `${progress}%` }}></div>
                    </div>
                  )}
                </div>
              </div>
            </Link>
          );
        })}
        {filteredDecks.length === 0 && (
          <div className="col-span-full py-12 text-center text-gray-500 dark:text-gray-400">
            No flashcard decks found matching your criteria.
          </div>
        )}
      </div>
    </div>
  );
}
