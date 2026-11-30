# Deck of Cards and Blackjack Game - Approach

## Entity Identification
The system models real-world entities found in a card game: `Card`, `Suit`, `Rank`, `Deck`, `Hand`, `Player`, and the `Game` itself.

## Inheritance vs Composition for Card Games
Instead of building a rigid hierarchy of specific games inheriting from a base game, we use composition.
A `BlackjackGame` uses a `Deck` and multiple `Player`s.
A `BlackjackHand` extends a base `Hand` to provide game-specific scoring logic. This keeps the base `Card` and `Deck` implementations clean and game-agnostic, allowing them to be reused for Poker, Hearts, etc.

## Ace Valuation Dynamic Reduction Algorithm
Blackjack scoring requires a dynamic approach to handle Aces. The `BlackjackHand` calculates a base score treating all Aces as 11. It also tracks the number of Aces in the hand.
If the total score exceeds 21 and there are Aces present, the algorithm reduces the score by 10 for each Ace until the score is 21 or less, or there are no more "soft" Aces.

## Player Turn and Betting Round State Transitions
The game follows a state machine flow:
1. **Betting**: Players place bets before cards are dealt.
2. **Dealing**: Initial cards are distributed (two to each player, two to the dealer).
3. **Player Turns**: Each player takes actions (Hit, Stand, Double Down) until they bust or stand.
4. **Dealer Turn**: The dealer reveals their hidden card and draws according to fixed rules (hit until >= 17).
5. **Settlement**: Win/loss/push conditions are evaluated, and payouts are handled.

## Multi-Deck Shoe Management
To support professional Blackjack rules and prevent card counting, a "shoe" composed of multiple decks is used. Our `Deck` class can be generalized or composed to hold $N \times 52$ cards, which are shuffled together.

## Key Decisions and Why
| Decision | Alternative rejected | Why |
| --- | --- | --- |
| Composition over a game hierarchy | `BlackjackGame extends Game` with card logic baked in | Keeps `Card` and `Deck` game-agnostic; Poker and Hearts reuse them without surgery. |
| `BlackjackHand extends Hand` for scoring | Game-specific fields on the base `Hand` | The base hand stays a clean card container; Ace reduction lives only where the rules demand it. |
| Aces counted dynamically (reduce by 10 while bust) | Two parallel scores tracked everywhere | One base score plus an ace count is a single source of truth; the reduction loop is local and testable. |
| Explicit state machine for the round | Free-form method calls in any order | Betting, dealing, player turns, dealer turn, settlement: illegal transitions become impossible, not just discouraged. |
| Multi-deck shoe as N x 52 in one `Deck` | A special `Shoe` class | The shoe is just a bigger deck; one shuffle path, one draw path, no parallel implementation. |

## Step-by-Step Plan
1. Model `Suit`, `Rank`, `Card` as immutable values; cards never change, only locations do.
2. Build `Deck` with shuffle and draw; generalize capacity so a shoe is N decks shuffled together.
3. Build `Hand` as the card container, then `BlackjackHand extends Hand` (the v3 code also has it implement `Comparable<BlackjackHand>`) with the dynamic Ace reduction.
4. Build `Player` holding hands and chips; the v3 code names `BlackjackGame` as the orchestrator.
5. Implement the round state machine: betting, dealing, player turns (hit, stand, double down), dealer turn (hit until >= 17), settlement.
6. Pin the scoring edge cases with fixtures: 4 Aces and a 7 (15, not 51), soft 17, bust with reducible Aces.

## Risks and Mitigations
- **Ace miscounting**: the classic bug; the reduction loop (subtract 10 per soft Ace while over 21) handles all combinations, and the 4-Aces fixture proves it.
- **Deck exhaustion mid-hand**: define the contract before coding: reshuffle the discards into the shoe or fail the hand; silence is the bug.
- **Illegal state transitions**: hit during betting, settle twice; the state machine rejects them structurally.
- **Leaking game rules into base classes**: `Hand` must not know what 21 is; every game-specific rule stays in the game-specific subclass.

## Invariants
- A card exists in exactly one place at a time: deck, one hand, or discards.
- The round state machine advances only along the declared transitions.
- A hand's score is always derivable from its cards; no cached score can drift.
- Base classes (`Card`, `Deck`, `Hand`) contain no game-specific rules.
