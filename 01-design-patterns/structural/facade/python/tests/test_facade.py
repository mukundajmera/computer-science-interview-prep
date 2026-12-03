"""Tests for Facade Pattern implementations."""
import os
import sys
import unittest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), "..", "v1-basic"))


class TestV1HomeTheaterFacade(unittest.TestCase):
    """Tests for V1 Basic Home Theater."""

    def test_home_theater_facade_exposes_simple_movie_workflow(self):
        from facade_demo import HomeTheaterFacade

        theater = HomeTheaterFacade()

        theater.watch_movie("Inception")
        theater.end_movie()


if __name__ == "__main__":
    unittest.main()
