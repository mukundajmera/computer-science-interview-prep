import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import test from "node:test";

const source = readFileSync(new URL("../src/app/flashcards/FlashcardCatalog.tsx", import.meta.url), "utf8");

test("flashcard progress counts only current cards not marked Again", () => {
  assert.match(source, /new Set\(deck\.cards\.map\(card => card\.id\)\)/);
  assert.match(source, /currentCardIds\.has\(cardId\) && grade !== "Again"/);
  assert.match(source, /if \(deck\.cardCount > 0\)/);
});

test("flashcard catalog labels the learned percentage with dark-mode text colors", () => {
  assert.match(source, /\{progress\}% learned/);
  assert.match(source, /text-gray-600 dark:text-gray-300/);
});
