import os
import sys
import threading
import unittest

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'src')))

from memory import BufferMemory, TokenLimitedMemory
from memory_v3 import BoundedTokenMemory, SynchronizedMemory
from message import Message, Role


def msg(text, role=Role.USER):
    return Message(role=role, content=text)


class TestBoundedTokenMemory(unittest.TestCase):
    def test_under_budget_matches_v1_exactly(self):
        v1 = TokenLimitedMemory(max_tokens=1000)
        v3 = BoundedTokenMemory(max_tokens=1000)
        for text in ("hello there", "how are you", "fine thanks"):
            v1.add_message(msg(text))
            v3.add_message(msg(text))
        self.assertEqual(v1.get_context(), v3.get_context())
        self.assertEqual(0, v3.eviction_count)

    def test_bounded_memory_evicts_oldest_on_write(self):
        v3 = BoundedTokenMemory(max_tokens=5)
        v3.add_message(msg("one two three"))    # 3 tokens, total 3
        v3.add_message(msg("four five six"))    # total 6 > 5 -> evict oldest
        self.assertEqual(1, v3.eviction_count)
        self.assertEqual(["four five six"], [m.content for m in v3.get_messages()])
        self.assertEqual(3, v3.retained_tokens)

    def test_newest_message_always_kept_even_over_budget(self):
        v3 = BoundedTokenMemory(max_tokens=2)
        v3.add_message(msg("a"))
        v3.add_message(msg("one two three four"))  # alone exceeds budget
        self.assertEqual(["one two three four"], [m.content for m in v3.get_messages()])

    def test_v1_retains_everything_v3_does_not(self):
        # The measurable difference: v1's storage grows unbounded; v3's is capped.
        v1 = TokenLimitedMemory(max_tokens=4)
        v3 = BoundedTokenMemory(max_tokens=4)
        for i in range(50):
            v1.add_message(msg(f"word{i} word{i}b"))
            v3.add_message(msg(f"word{i} word{i}b"))
        self.assertEqual(50, len(v1._conversation.get_messages()))  # v1 keeps all
        self.assertLessEqual(v3.retained_tokens, 4)                 # v3 is bounded
        self.assertGreater(v3.eviction_count, 0)

    def test_iter_context_streams_and_matches_get_context(self):
        v3 = BoundedTokenMemory(max_tokens=100)
        for text in ("one", "two", "three"):
            v3.add_message(msg(text))
        chunks = list(v3.iter_context())
        self.assertEqual(3, len(chunks))  # streamed one message at a time
        self.assertEqual("\n".join(chunks), v3.get_context())

    def test_clear_resets_counters(self):
        v3 = BoundedTokenMemory(max_tokens=4)
        for i in range(10):
            v3.add_message(msg(f"a b c {i}"))
        v3.clear()
        self.assertEqual([], v3.get_messages())
        self.assertEqual(0, v3.retained_tokens)
        self.assertEqual("", v3.get_context())


class TestSynchronizedMemory(unittest.TestCase):
    def test_no_lost_updates_under_concurrent_writes(self):
        memory = SynchronizedMemory(BufferMemory())
        threads = [
            threading.Thread(target=lambda: [memory.add_message(msg(f"m{i}")) for i in range(200)])
            for _ in range(8)
        ]
        for t in threads:
            t.start()
        for t in threads:
            t.join()
        self.assertEqual(1600, len(memory.get_messages()))

    def test_wrapped_strategy_semantics_preserved(self):
        plain = BufferMemory()
        wrapped = SynchronizedMemory(BufferMemory())
        for text in ("x", "y"):
            plain.add_message(msg(text))
            wrapped.add_message(msg(text))
        self.assertEqual(plain.get_context(), wrapped.get_context())
        wrapped.clear()
        self.assertEqual([], wrapped.get_messages())


if __name__ == '__main__':
    unittest.main()
