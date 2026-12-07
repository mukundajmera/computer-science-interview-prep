import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import test from "node:test";
import { fileURLToPath, pathToFileURL } from "node:url";
import ts from "typescript";

// Pure neighbour computation for flashcard decks. Needs no build, so it runs in CI.
const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const dir = fs.mkdtempSync(path.join(os.tmpdir(), "portal-decknav-"));
test.after(() => fs.rmSync(dir, { recursive: true, force: true }));
for (const name of ["neighbors", "deck-nav"]) {
  const src = fs.readFileSync(path.join(portalRoot, `src/content/${name}.ts`), "utf-8");
  fs.writeFileSync(
    path.join(dir, `${name}.mjs`),
    ts
      .transpileModule(src, { compilerOptions: { module: ts.ModuleKind.ES2022, target: ts.ScriptTarget.ES2022 } })
      .outputText.replace('"./neighbors"', '"./neighbors.mjs"')
  );
}
const { deckNav } = await import(pathToFileURL(path.join(dir, "deck-nav.mjs")).href);

const decks = ["a", "b", "c", "d"].map((id) => ({ id, title: `Deck ${id}` }));
const hrefs = (r) => [r.prev && r.prev.href, r.next && r.next.href];

test("a middle deck links to the deck before and after it, in list order", () => {
  assert.deepEqual(hrefs(deckNav(decks, "b")), ["/flashcards/a", "/flashcards/c"]);
  assert.deepEqual(hrefs(deckNav(decks, "c")), ["/flashcards/b", "/flashcards/d"]);
});

test("the first deck has no previous and the last has no next", () => {
  assert.deepEqual(hrefs(deckNav(decks, "a")), [null, "/flashcards/b"]);
  assert.deepEqual(hrefs(deckNav(decks, "d")), ["/flashcards/c", null]);
  assert.deepEqual(hrefs(deckNav([decks[0]], "a")), [null, null]);
});

test("links carry the deck title and an unknown id has no neighbours", () => {
  assert.deepEqual(deckNav(decks, "b").prev, { href: "/flashcards/a", title: "Deck a" });
  assert.deepEqual(deckNav(decks, "b").next, { href: "/flashcards/c", title: "Deck c" });
  assert.deepEqual(hrefs(deckNav(decks, "zzz")), [null, null]);
  assert.deepEqual(hrefs(deckNav([], "a")), [null, null]);
});
