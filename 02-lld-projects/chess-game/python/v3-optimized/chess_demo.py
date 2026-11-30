"""
Chess Game - V3 Optimized demo.

Shows legal move generation (with castling, en passant, promotion),
checkmate detection, and perft node counts for the start position.
"""
from game import Game


def main():
    game = Game()
    game.display_board()
    for depth in (1, 2, 3):
        print(f"perft({depth}) = {game.perft(depth)}")

    # Fool's mate: 1. f3 e5 2. g4 Qh4#
    mate = Game()
    for move in ("f2f3", "e7e5", "g2g4", "d8h4"):
        ok = mate.make_move(__import__('position').Position.from_algebraic(move[:2]),
                            __import__('position').Position.from_algebraic(move[2:]))
        assert ok, move
    print(f"After 1.f3 e5 2.g4 Qh4: state={mate.game_state.value}")


if __name__ == '__main__':
    main()
