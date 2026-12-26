import { getCachedDecks } from "@/content/flashcards";
import { FlashcardCatalog } from "./FlashcardCatalog";
import { pageMetadata } from "@/lib/page-metadata";

export const metadata = pageMetadata("/flashcards", {
  title: "Flashcards - System Design Prep",
  description: "Test your knowledge with spaced repetition flashcards for HLD, LLD, and GenAI.",
});

export default function FlashcardsPage() {
  const decks = getCachedDecks();
  const categories = Array.from(new Set(decks.map((deck) => deck.category)));

  return (
    <div data-pagefind-body="" className="max-w-6xl mx-auto py-8 px-4 sm:px-6 lg:px-8">
      <div className="mb-8">
        <h1 className="text-3xl font-extrabold text-gray-900 dark:text-gray-100 tracking-tight mb-2">
          🧠 Interview Flashcards
        </h1>
        <p className="text-lg text-gray-600 dark:text-gray-300">
          Review core concepts across {categories.join(", ")}.
        </p>
      </div>
      
      <FlashcardCatalog decks={decks} />
    </div>
  );
}
