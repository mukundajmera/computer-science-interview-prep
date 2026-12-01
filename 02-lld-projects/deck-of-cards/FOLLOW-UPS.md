# Deck of Cards and Blackjack Game - Follow-Up Questions

## Follow-up questions
* How would you implement card counting tracking (e.g., the Hi-Lo system)?
  - *Direction:* a running count updated on every revealed card (low cards +1, high cards -1), normalized by decks remaining in the shoe for the true count. It rides the existing deal flow; no game rules change.
* How would you support split hands, including the specific restrictions on splitting Aces (often only one additional card is allowed)?
  - *Direction:* a `Player` holds a list of `Hand`s instead of one; splitting clones the pair into two hands, each with its own bet. Split Aces get exactly one card each and no further actions, a per-hand flag the state machine enforces.
* How would you implement an "Insurance" betting feature against a dealer's Ace?
  - *Direction:* a side bet offered in the betting phase when the dealer's upcard is an Ace, resolved immediately after the dealer's hidden card is revealed, before player turns. It pays 2:1 if the dealer has blackjack and is lost otherwise.

## Variants and extensions
* **Multi-deck Shoe**: Extend the game to use 6 or 8 decks shuffled together.
* **Poker Extension**: Reuse the `Card` and `Deck` classes to implement a Poker hand evaluator.

## Interviewer probes to prepare
* "What happens if the deck runs out of cards in the middle of a hand?"
  - *Direction:* this must be a designed answer, not a crash: either reshuffle the discard pile into the shoe (standard casino behavior) or declare the hand void; the chosen contract goes in the draw path.
* "Show me how your scoring algorithm handles a hand with 4 Aces and a 7."
  - *Direction:* base score treats all Aces as 11: 44 + 7 = 51, bust. Reduce by 10 per soft Ace: 51 -> 41 -> 31 -> 21. The loop stops there because 21 is legal; final score 21, with one Ace still counted as 11. Walk the loop out loud; the stopping condition (score <= 21, not all Aces exhausted) is the point of the question.
* "How would you handle a multiplayer scenario where players act concurrently vs sequentially?"
  - *Direction:* sequentially is the honest casino answer: turns are ordered, so the state machine serializes players naturally. Concurrency only appears across independent tables, which are separate `BlackjackGame` instances with no shared state.

## 4. How would you persist and replay a game?
Record every action (bets, deals, hits, stands) as an event log keyed by round. Replaying the log against the same shuffled shoe reconstructs any game state deterministically, which also gives you dispute resolution and audit for free.
- *Direction:* the shuffle must be seedable or recorded, or replay diverges; the deck's shuffle is part of the event stream's contract.

## 5. How would you detect a player colluding or the dealer making mistakes?
Log every state transition with timestamps and validate the log against the rules: dealer drew on 17, a player hit after standing, payouts that do not match outcomes. The state machine's transition history is the audit trail.
- *Direction:* the state machine already forbids illegal transitions; this question is about verifying the record, which argues for emitting an event per transition.

## Probes Worth Volunteering
- The Ace reduction invariant: subtracting 10 per soft Ace is equivalent to flipping an Ace from 11 to 1, and the loop never reduces past a legal score.
- Where the randomness lives: shuffle takes an injectable source, so tests pin decks and replay works.
- Settlement order: insurance resolves on the dealer's reveal, before player turns; getting the order wrong pays the wrong bets.

## Questions to Ask Back
- "One deck or a shoe?" The shoe changes the `Deck` capacity and the counting extension's normalization.
- "Which player actions are in scope?" Hit, stand, double down are the baseline; split and insurance are named extensions with real state-machine consequences.
- "Sequential or concurrent players?" Sequential is the honest default; concurrency buys nothing inside one round.

## Mid vs Senior vs Staff
- **Mid** probes features: splits, insurance, multi-deck shoes, persistence.
- **Senior** probes rules-as-code: Ace reduction edge cases, per-hand restrictions, the settlement matrix.
- **Staff** probes the model's reuse: what Poker inherits unchanged, why composition keeps `Card`/`Deck` clean, and where randomness is injected for testability.

## Extension Interactions Worth Naming
- Splits plus the shoe: two split hands draw twice as fast, so deck exhaustion mid-hand stops being hypothetical; the draw-path contract matters more.
- Insurance plus settlement order: insurance must resolve on the dealer's reveal, before player actions, or a doubled-down player gets paid insurance money on a hand the dealer already won.
- Persistence plus split: the event log must record which hand each action targets, or replays of split rounds misattribute cards.

## Beginner vs Staff
A beginner models the cards. A Staff candidate models the game as a state machine over immutable cards, with scoring as a pure function of the hand, and every casino rule landing as a named transition or restriction.
