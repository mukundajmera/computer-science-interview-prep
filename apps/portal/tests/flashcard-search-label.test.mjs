import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

test("flashcard catalog search input has an accessible name", () => {
  const src = readFileSync(new URL("../src/app/flashcards/FlashcardCatalog.tsx", import.meta.url), "utf8");
  const input = src.match(/<input[^>]*>/s)?.[0] ?? "";
  assert.match(input, /aria-label="Search flashcards"/);
});
