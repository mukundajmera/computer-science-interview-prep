"use client";

import { useState, useEffect, useCallback } from "react";
import { Flashcard } from "@/content/flashcards";
import { MarkdownRenderer } from "@/components/content/MarkdownRenderer";
import Link from "next/link";
import { clampIndex, indexAfterGrade, nextIndex } from "@/lib/flashcard-index";
import {
  scheduleReview,
  dueCardIds,
  type CardReviewState,
  type ReviewGrade,
} from "@/lib/spaced-repetition";
import {
  parseProgressState,
  STORAGE_KEY,
} from "@/lib/progress-schema";
import { readRecord } from "@/lib/safe-storage";
import { browserStorage, resetDeck } from "@/components/progress/reset-storage";

/** Reviews are keyed per card inside the shared progress object */
export function reviewKey(deckId: string, cardId: string): string {
  return `flashcard:${deckId}:${cardId}`;
}

function loadReviews(deckId: string): Record<string, CardReviewState> {
  try {
    const state = parseProgressState(localStorage.getItem(STORAGE_KEY));
    const all = state.reviews?.cards ?? {};
    const prefix = `flashcard:${deckId}:`;
    const out: Record<string, CardReviewState> = {};
    for (const [key, value] of Object.entries(all)) {
      if (key.startsWith(prefix)) out[key] = value;
    }
    return out;
  } catch {
    return {};
  }
}

function saveReview(deckId: string, cardId: string, next: CardReviewState) {
  try {
    const state = parseProgressState(localStorage.getItem(STORAGE_KEY));
    const cards = { ...(state.reviews?.cards ?? {}) };
    cards[reviewKey(deckId, cardId)] = next;
    state.reviews = { version: 1, cards };
    localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
  } catch {}
}

interface RenderedFlashcard extends Flashcard {
  frontHtml: string;
  backHtml: string;
}

interface FlashcardViewerProps {
  deckId: string;
  cards: RenderedFlashcard[];
}

export function FlashcardViewer({ deckId, cards: initialCards }: FlashcardViewerProps) {
  const [cards, setCards] = useState<RenderedFlashcard[]>(initialCards);
  const [currentIndex, setCurrentIndex] = useState(0);
  const [isFlipped, setIsFlipped] = useState(false);
  const [isShuffled, setIsShuffled] = useState(false);
  const [progress, setProgress] = useState<Record<string, string>>({});
  const [reviews, setReviews] = useState<Record<string, CardReviewState>>({});
  const [dueOnly, setDueOnly] = useState(false);

  useEffect(() => {
    setProgress(
      readRecord(
        `flashcard-progress-${deckId}`,
        (v): v is string => typeof v === "string"
      )
    );
    setReviews(loadReviews(deckId));
  }, [deckId]);

  const saveProgress = (cardId: string, grade: string) => {
    const newProgress = { ...progress, [cardId]: grade };
    setProgress(newProgress);
    try {
      localStorage.setItem(`flashcard-progress-${deckId}`, JSON.stringify(newProgress));
    } catch {}
  };

  /** Grade the current card: schedule the next review (SM-2) and persist it */
  const gradeCard = (cardId: string, grade: ReviewGrade) => {
    const key = reviewKey(deckId, cardId);
    const next = scheduleReview(reviews[key], grade, new Date());
    const newReviews = { ...reviews, [key]: next };
    setReviews(newReviews);
    saveReview(deckId, cardId, next);
    saveProgress(cardId, grade.charAt(0).toUpperCase() + grade.slice(1));
    return newReviews;
  };

  /**
   * Grade, then move on. In "Review due" mode a card graded good, hard or easy
   * leaves the list and the next card shifts into its slot, so the position
   * stays; "again" keeps the card due, so the position advances.
   */
  const gradeAndAdvance = (cardId: string, grade: ReviewGrade) => {
    const newReviews = gradeCard(cardId, grade);
    const newDue = dueCardIds(stripDeckPrefix(newReviews), cardIds, new Date());
    const newCount = dueOnly ? cards.filter((c) => newDue.includes(c.id)).length : cards.length;
    setIsFlipped(false);
    setCurrentIndex((prev) => indexAfterGrade(prev, dueOnly, displayedCount, newCount));
  };

  const cardIds = cards.map((c) => c.id);
  const stripDeckPrefix = (all: Record<string, CardReviewState>) =>
    Object.fromEntries(
      Object.entries(all).map(([k, v]) => [k.replace(`flashcard:${deckId}:`, ""), v])
    );
  const dueIds = dueCardIds(stripDeckPrefix(reviews), cardIds, new Date());
  const displayedCards = dueOnly ? cards.filter((c) => dueIds.includes(c.id)) : cards;

  const displayedCount = displayedCards.length;

  const handleFlip = useCallback(() => {
    setIsFlipped(prev => !prev);
  }, []);

  const handleNext = useCallback(() => {
    setIsFlipped(false);
    setCurrentIndex(prev => nextIndex(prev, displayedCount));
  }, [displayedCount]);

  const handlePrev = useCallback(() => {
    setIsFlipped(false);
    setCurrentIndex(prev => {
      const shown = clampIndex(prev, displayedCount);
      return shown > 0 ? shown - 1 : shown;
    });
  }, [displayedCount]);

  useEffect(() => {
    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.defaultPrevented || e.metaKey || e.ctrlKey || e.altKey) return;
      const el = e.target as { closest?: (s: string) => unknown } | null | undefined;
      if (el?.closest?.('input, textarea, select, button, a, [contenteditable="true"], [role="dialog"]')) return;
      if (e.code === "Space") {
        e.preventDefault();
        handleFlip();
      } else if (e.code === "ArrowRight") {
        handleNext();
      } else if (e.code === "ArrowLeft") {
        handlePrev();
      }
    };
    window.addEventListener("keydown", handleKeyDown);
    return () => window.removeEventListener("keydown", handleKeyDown);
  }, [handleFlip, handleNext, handlePrev]);

  const toggleShuffle = () => {
    if (isShuffled) {
      setCards(initialCards);
      setCurrentIndex(0);
      setIsShuffled(false);
    } else {
      const shuffled = [...cards].sort(() => Math.random() - 0.5);
      setCards(shuffled);
      setCurrentIndex(0);
      setIsShuffled(true);
    }
    setIsFlipped(false);
  };

  const exportToAnki = () => {
    // TSV format: front \t back
    const tsvRows = initialCards.map(c => {
      // Escape tabs and newlines
      const front = c.front.replace(/\t/g, " ").replace(/\n/g, "<br>");
      const back = c.back.replace(/\t/g, " ").replace(/\n/g, "<br>");
      return `${front}\t${back}`;
    });
    const tsvContent = tsvRows.join("\n");
    const blob = new Blob([tsvContent], { type: "text/tab-separated-values" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = `${deckId}-anki.tsv`;
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    URL.revokeObjectURL(url);
  };

  const handleResetDeck = () => {
    if (
      typeof window !== "undefined" &&
      !window.confirm(
        "Reset all grades and review schedules for this deck? This cannot be undone."
      )
    ) {
      return;
    }
    resetDeck(browserStorage(), deckId);
    setProgress({});
    setReviews({});
    setCards(initialCards);
    setIsShuffled(false);
    setDueOnly(false);
    setCurrentIndex(0);
    setIsFlipped(false);
  };

  const toolbar = (
    <div className="w-full flex flex-wrap justify-between items-center gap-2 mb-6">
      <Link href="/flashcards" className="text-blue-600 dark:text-blue-400 hover:underline">
        &larr; Back to Decks
      </Link>
      <div className="flex flex-wrap gap-2 items-center">
        <span className="text-sm text-gray-500 dark:text-gray-400" aria-label="cards due today">
          {dueIds.length} due today
        </span>
        <button
          onClick={() => { setDueOnly(prev => !prev); setCurrentIndex(0); setIsFlipped(false); }}
          className={`px-3 py-1 text-sm rounded ${dueOnly ? "bg-blue-100 text-blue-800 dark:bg-blue-900 dark:text-blue-200" : "bg-gray-100 text-gray-700 dark:bg-gray-800 dark:text-gray-200"}`}
        >
          {dueOnly ? "Reviewing due" : "Review due"}
        </button>
        <button
          onClick={toggleShuffle}
          className={`px-3 py-1 text-sm rounded ${isShuffled ? "bg-blue-100 text-blue-800 dark:bg-blue-900 dark:text-blue-200" : "bg-gray-100 text-gray-700 dark:bg-gray-800 dark:text-gray-200"}`}
        >
          {isShuffled ? "🔀 Shuffled" : "Shuffle"}
        </button>
        <button
          onClick={exportToAnki}
          className="px-3 py-1 text-sm bg-gray-100 text-gray-700 rounded hover:bg-gray-200 dark:bg-gray-800 dark:text-gray-200 dark:hover:bg-gray-600"
        >
          Export Anki TSV
        </button>
        <button
          onClick={handleResetDeck}
          className="px-3 py-1 text-sm rounded bg-red-100 text-red-700 hover:bg-red-200 dark:bg-red-900 dark:text-red-200 dark:hover:bg-red-800"
        >
          Reset this deck
        </button>
      </div>
    </div>
  );

  if (cards.length === 0) return <div>No cards in this deck.</div>;
  if (displayedCards.length === 0) {
    return (
      <div className="flex flex-col h-full">
        {toolbar}
        <div className="flex flex-1 flex-col items-center justify-center gap-4">
          <p className="text-gray-600 dark:text-gray-300">No cards due today in this deck.</p>
          <div className="flex flex-wrap gap-2">
            <button
              onClick={() => { setDueOnly(false); setCurrentIndex(0); }}
              className="px-4 py-2 bg-blue-600 text-white rounded-md"
            >
              Review all cards
            </button>
            <button
              onClick={handleResetDeck}
              className="px-4 py-2 bg-red-100 text-red-700 hover:bg-red-200 rounded-md font-medium dark:bg-red-900 dark:text-red-200 dark:hover:bg-red-800"
            >
              Reset this deck
            </button>
          </div>
        </div>
      </div>
    );
  }

  const currentCard = displayedCards[clampIndex(currentIndex, displayedCards.length)];
  const currentGrade = progress[currentCard.id];

  return (
    <div className="flex flex-col h-full items-center relative" style={{ perspective: "1000px" }}>
      
      {/* Top Bar */}
      {toolbar}

      {/* Card Area */}
      <div 
        className="relative w-full max-w-2xl aspect-[4/3] sm:aspect-video cursor-pointer"
        onClick={handleFlip}
      >
        <div 
          className="w-full h-full transition-transform duration-500"
          style={{ transformStyle: "preserve-3d", transform: isFlipped ? "rotateY(180deg)" : "rotateY(0deg)" }}
        >
          {/* Front */}
          <div 
            className="absolute inset-0 bg-white border-2 border-gray-200 rounded-xl shadow-lg p-8 flex flex-col justify-center items-center text-center dark:bg-gray-900 dark:border-gray-700"
            style={{ backfaceVisibility: "hidden" }}
          >
            <div className="text-sm text-gray-400 absolute top-4 left-4">Question</div>
            {currentGrade && (
              <div className="absolute top-4 right-4 text-xs font-bold uppercase tracking-wider text-gray-500 dark:text-gray-400">
                Last: {currentGrade}
              </div>
            )}
            <div className="max-w-full overflow-y-auto">
              <MarkdownRenderer html={currentCard.frontHtml} />
            </div>
          </div>

          {/* Back */}
          <div 
            data-pagefind-ignore=""
            className="absolute inset-0 bg-gray-50 border-2 border-gray-300 rounded-xl shadow-lg p-8 flex flex-col justify-center items-center text-center dark:bg-gray-800 dark:border-gray-600"
            style={{ backfaceVisibility: "hidden", transform: "rotateY(180deg)" }}
          >
            <div className="text-sm text-gray-400 absolute top-4 left-4">Answer</div>
            <div className="max-w-full overflow-y-auto text-left w-full h-full pt-6">
              <MarkdownRenderer html={currentCard.backHtml} />
            </div>
          </div>
        </div>
      </div>

      {/* Controls */}
      <div className="w-full max-w-2xl mt-8 flex flex-col gap-4">
        {/* Grading Buttons - Only show when flipped */}
        <div className={`flex justify-center gap-2 sm:gap-4 transition-opacity duration-300 ${isFlipped ? "opacity-100" : "opacity-0 pointer-events-none"}`}>
          <button onClick={(e) => { e.stopPropagation(); gradeAndAdvance(currentCard.id, "again"); }} className="px-4 py-2 bg-red-100 text-red-700 hover:bg-red-200 rounded-md font-medium dark:bg-red-900 dark:text-red-200 dark:hover:bg-red-800">Again</button>
          <button onClick={(e) => { e.stopPropagation(); gradeAndAdvance(currentCard.id, "hard"); }} className="px-4 py-2 bg-orange-100 text-orange-700 hover:bg-orange-200 rounded-md font-medium dark:bg-orange-900 dark:text-orange-200 dark:hover:bg-orange-800">Hard</button>
          <button onClick={(e) => { e.stopPropagation(); gradeAndAdvance(currentCard.id, "good"); }} className="px-4 py-2 bg-blue-100 text-blue-700 hover:bg-blue-200 rounded-md font-medium dark:bg-blue-900 dark:text-blue-200 dark:hover:bg-blue-800">Good</button>
          <button onClick={(e) => { e.stopPropagation(); gradeAndAdvance(currentCard.id, "easy"); }} className="px-4 py-2 bg-green-100 text-green-700 hover:bg-green-200 rounded-md font-medium dark:bg-green-900 dark:text-green-200 dark:hover:bg-green-800">Easy</button>
        </div>

        {/* Navigation */}
        <div className="flex justify-between items-center w-full px-4 text-gray-500 dark:text-gray-400">
          <button 
            onClick={handlePrev}
            disabled={currentIndex === 0}
            className="px-4 py-2 disabled:opacity-50 hover:text-gray-900 dark:hover:text-gray-100"
          >
            &larr; Prev
          </button>
          <div className="text-sm">
            {clampIndex(currentIndex, displayedCards.length) + 1} / {displayedCards.length}
          </div>
          <button 
            onClick={handleNext}
            disabled={currentIndex >= displayedCards.length - 1}
            className="px-4 py-2 disabled:opacity-50 hover:text-gray-900 dark:hover:text-gray-100"
          >
            Next &rarr;
          </button>
        </div>
      </div>

      <div className="mt-4 text-xs text-gray-400 text-center">
        Tip: Use Spacebar to flip, Arrow keys to navigate
      </div>
    </div>
  );
}
