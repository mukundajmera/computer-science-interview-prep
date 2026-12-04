"""
Tests for the v3-optimized track of Snake and Ladder.

v3 adds turn timeouts: play_turn(delay=...) skips the current player when
their turn takes longer than turn_timeout_seconds.
"""
import unittest
import sys
import os
import threading
import importlib.util


def load_v3_game():
    """Load the v3 game module with the v3 sibling modules on sys.modules."""
    base_path = os.path.join(os.path.dirname(__file__), '..', 'v3-optimized')
    sys.path.insert(0, base_path)
    old = {}
    try:
        for name in ('game_entities', 'board', 'game'):
            old[name] = sys.modules.pop(name, None)
        import game as gmod
    finally:
        sys.path.pop(0)
        for name, mod in old.items():
            if mod is not None:
                sys.modules[name] = mod
            else:
                sys.modules.pop(name, None)
    return gmod


class TestV3ConcurrentSnakeAndLadder(unittest.TestCase):
    """Tests for V3 Concurrent Snake and Ladder"""

    def test_concurrent_games(self):
        """Multiple games should run concurrently"""
        gmod = load_v3_game()
        Game = gmod.Game

        winners = []
        lock = threading.Lock()

        def play_game(game_num):
            g = Game()
            g.add_player(f"Player{game_num}A")
            g.add_player(f"Player{game_num}B")
            winner = g.play_game()
            with lock:
                winners.append(winner)

        threads = []
        for i in range(3):
            t = threading.Thread(target=play_game, args=(i,))
            threads.append(t)
            t.start()

        for t in threads:
            t.join()

        # All games should have completed
        self.assertEqual(len(winners), 3)


class TestV3OptimizedSnakeAndLadder(unittest.TestCase):
    """Tests for V3 Optimized Snake and Ladder with Turn Timeout"""

    def test_turn_timeout_rule(self):
        """Player should lose turn if they exceed timeout"""
        gmod = load_v3_game()
        Game = gmod.Game

        # Use small timeout for test
        game = Game(turn_timeout_seconds=0.1)
        game.add_player("Alice")
        game.add_player("Bob")
        game.start_game()

        self.assertEqual(game.current_player.name, "Alice")

        # Alice plays with delay > 0.1; time.sleep never undersleeps, so
        # elapsed is always above the timeout.
        game.play_turn(delay=0.15)

        # Alice's turn was skipped due to timeout
        self.assertEqual(game.current_player.name, "Bob")
        self.assertEqual(game.players[0].position, 0) # Alice didn't move

        # Bob plays normally
        game.play_turn()
        self.assertEqual(game.current_player.name, "Alice")
        self.assertGreater(game.players[1].position, 0) # Bob moved

    def test_fast_turn_is_not_timed_out(self):
        """A turn with no delay runs even with a tiny timeout."""
        gmod = load_v3_game()
        Game = gmod.Game

        game = Game(turn_timeout_seconds=0.2)
        game.add_player("Alice")
        game.add_player("Bob")
        game.start_game()

        game.play_turn(delay=0)

        # Alice moved and the turn passed to Bob
        self.assertGreater(game.players[0].position, 0)
        self.assertEqual(game.current_player.name, "Bob")

    def test_repeated_timeouts_cycle_back(self):
        """Edge case: every player can be skipped; play returns to the start."""
        gmod = load_v3_game()
        Game = gmod.Game

        game = Game(turn_timeout_seconds=0.05)
        game.add_player("Alice")
        game.add_player("Bob")
        game.start_game()

        game.play_turn(delay=0.1)  # Alice skipped
        game.play_turn(delay=0.1)  # Bob skipped

        self.assertEqual(game.current_player.name, "Alice")
        self.assertEqual(game.players[0].position, 0)
        self.assertEqual(game.players[1].position, 0)

    def test_turn_timeout_seconds_property(self):
        """The configured timeout is readable."""
        gmod = load_v3_game()
        Game = gmod.Game

        self.assertEqual(Game(turn_timeout_seconds=2.5).turn_timeout_seconds, 2.5)
        self.assertEqual(Game().turn_timeout_seconds, 5.0)


if __name__ == "__main__":
    unittest.main()
