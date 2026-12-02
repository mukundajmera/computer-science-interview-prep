# Deck of Cards and Blackjack Game - Design

## Cross-links
* [Problem Definition](PROBLEM.md)
* [Approach](APPROACH.md)
* [Code Walkthrough](CODE-WALKTHROUGH.md)

## System Architecture

The core architecture separates the generic card components from the Blackjack-specific rules.

* **Core Models**: `Suit`, `Rank`, `Card`, `Deck`, `Hand`.
* **Game Specific**: `BlackjackHand`, `Player`, `Dealer`, `BlackjackGame`.

### Responsibilities and data flow

`Deck` holds the cards and a deal index; `Hand` is a plain card container; `BlackjackHand` adds scoring; `Player` holds hands and chips; `BlackjackGame` owns the round. In the `v3-optimized` Python code (`deck.py`, `hand.py`, `game.py`) the deck is built from every suit and rank pair, so 4 suits x 13 ranks = 52 cards. `shuffle()` shuffles the list and resets the deal index to 0. `deal_card()` returns the card at the index and moves the index forward by one, and it raises `ValueError` when the index has reached the end. Nothing is removed from the list, so `remaining_cards()` is just the length minus the index.

### Worked scoring numbers

`get_score()` counts every Ace as 11 and then subtracts 10 per Ace while the total is over 21. Four Aces and a 7 start at 4 x 11 + 7 = 51, then drop by 10 three times (41, 31, 21), and the loop stops at 21 with one Ace still counted as 11, so the hand is soft. A hand of Ace and King is 21 on two cards, so `is_blackjack()` is true; the same total on three cards is not.

### Failure handling and trade-offs

The v3 `GameState` runs BETTING, DEALING, INSURANCE, PLAYER_TURNS, DEALER_TURN, SETTLEMENT, and `double_down` raises `ValueError` outside PLAYER_TURNS or when the hand has more than two cards. The v3 dealer also hits on a soft 17 (`game.py`, `play_dealer_turn`), which is stricter than the plain "hit until 17 or higher" rule in `PROBLEM.md`. The v3 `Deck` is a single 52-card deck with no discard pile, so a long session ends in `ValueError`; a shoe or reshuffle is a stated risk in `APPROACH.md`, not something this code does.

## Class Diagram

```mermaid
classDiagram
    class Suit {
        <<enumeration>>
        CLUBS, DIAMONDS, HEARTS, SPADES
    }
    class Rank {
        <<enumeration>>
        TWO, THREE, FOUR, ..., KING, ACE
    }
    class Card {
        -Suit suit
        -Rank rank
        +getSuit() Suit
        +getRank() Rank
    }
    class Deck {
        -List~Card~ cards
        +shuffle()
        +dealCard() Card
    }
    class Hand {
        #List~Card~ cards
        +addCard(Card c)
        +getCards() List~Card~
        +clear()
    }
    class BlackjackHand {
        +getScore() int
        +isBust() boolean
        +isBlackjack() boolean
    }
    class Player {
        -String name
        -BlackjackHand hand
        -int balance
        -int currentBet
        +placeBet(int amount)
        +receiveWinnings(int amount)
    }
    class BlackjackGame {
        -Deck deck
        -List~Player~ players
        -BlackjackHand dealerHand
        +playRound()
    }

    Card --> Suit
    Card --> Rank
    Deck "1" o-- "many" Card
    Hand "1" o-- "many" Card
    BlackjackHand --|> Hand
    Player "1" *-- "1" BlackjackHand
    BlackjackGame --> Deck
    BlackjackGame "1" *-- "many" Player
```

## Sequence Diagram (Full Round)

```mermaid
sequenceDiagram
    participant Game
    participant Player
    participant Dealer
    participant Deck

    Game->>Deck: shuffle()
    Game->>Player: placeBet()
    
    rect rgb(200, 200, 200)
    Note over Game, Deck: Dealing Phase
    Game->>Deck: dealCard()
    Deck-->>Game: Card
    Game->>Player: addCard()
    Game->>Deck: dealCard()
    Game->>Dealer: addCard() (Face up)
    Game->>Deck: dealCard()
    Game->>Player: addCard()
    Game->>Deck: dealCard()
    Game->>Dealer: addCard() (Face down)
    end

    rect rgb(220, 220, 255)
    Note over Game, Player: Player Turn
    loop Until Stand or Bust
        Game->>Player: promptAction()
        alt Hit
            Player->>Game: hit
            Game->>Deck: dealCard()
            Game->>Player: addCard()
        else Stand
            Player->>Game: stand
        end
    end
    end

    rect rgb(255, 220, 220)
    Note over Game, Dealer: Dealer Turn
    loop Until Score >= 17
        Game->>Deck: dealCard()
        Game->>Dealer: addCard()
    end
    end

    Note over Game, Player: Settlement Phase
    Game->>Game: resolveBets()
    Game->>Player: payout() / collect()
```

## Patterns
* **State Pattern**: The `BlackjackGame` naturally flows through states (Betting, Dealing, PlayerTurns, DealerTurn, Settlement). Although simple implementations might use sequential methods, complex multi-player flows benefit from a State machine.
* **Template Method Pattern**: A base `Game` class could define the skeleton `play()` algorithm, delegating specific rules (like `checkWinCondition`) to subclasses like `BlackjackGame` or `PokerGame`.
* **Strategy Pattern**: Dealer AI uses a fixed strategy (Hit until 17). Players could theoretically be automated using strategies.
