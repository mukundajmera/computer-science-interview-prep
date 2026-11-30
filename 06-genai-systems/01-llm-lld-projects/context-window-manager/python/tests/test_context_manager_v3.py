import asyncio
import importlib.util
import os
import sys
import unittest


def _load(name, relpath):
    if name in sys.modules:
        return sys.modules[name]
    path = os.path.abspath(os.path.join(os.path.dirname(__file__), relpath))
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    sys.modules[name] = module
    spec.loader.exec_module(module)
    return module


v1 = _load("context_manager_v1", "../v1-basic/context_manager.py")
v3 = _load("context_manager_v3", "../v3-optimized/context_manager_v3.py")

Priority = v1.Priority


class CountingTokenizer(v1.TokenizerInterface):
    def __init__(self):
        self.calls = 0

    def estimate_tokens(self, text: str) -> int:
        self.calls += 1
        return len(text.split())


def fill(manager, tokenizer=None):
    manager.add_segment("system rules here", Priority.SYSTEM, "sys")
    manager.add_segment("old chat history one two three", Priority.HISTORY, "h1")
    manager.add_segment("older history four five six", Priority.HISTORY, "h2")
    manager.add_segment("retrieved doc alpha beta", Priority.RAG_CONTEXT, "r1")
    manager.add_segment("tool schema gamma", Priority.TOOL_DEF, "t1")
    manager.add_segment("user asks now", Priority.USER_QUERY, "q1")


class TestContextWindowManagerV3(unittest.TestCase):
    def test_parity_no_eviction_needed(self):
        m1 = v1.ContextWindowManager(100)
        m3 = v3.IndexedContextWindowManager(100)
        fill(m1)
        fill(m3)
        self.assertEqual(m1.compile(), m3.compile())

    def test_parity_with_eviction_and_attention_order(self):
        m1 = v1.ContextWindowManager(10)
        m3 = v3.IndexedContextWindowManager(10)
        fill(m1)
        fill(m3)
        self.assertEqual(m1.compile(), m3.compile())

    def test_parity_overflow_error(self):
        m1 = v1.ContextWindowManager(3)
        m3 = v3.IndexedContextWindowManager(3)
        fill(m1)
        fill(m3)
        with self.assertRaises(v1.ContextOverflowError):
            m1.compile()
        with self.assertRaises(v1.ContextOverflowError):
            m3.compile()

    def test_summarization_check_matches_v1_without_scanning(self):
        m1 = v1.ContextWindowManager(10, soft_limit_ratio=0.5)
        m3 = v3.IndexedContextWindowManager(10, soft_limit_ratio=0.5)
        fill(m1)
        fill(m3)
        self.assertEqual(m1.requires_summarization(), m3.requires_summarization())
        # v3 answered from a counter: zero segment visits for the check itself
        self.assertEqual(0, m3.operation_counts()["summarization_segment_visits"])

    def test_repeated_compile_is_cached(self):
        m3 = v3.IndexedContextWindowManager(10)
        fill(m3)
        first = m3.compile()
        second = m3.compile()
        self.assertEqual(first, second)
        self.assertEqual(1, m3.operation_counts()["eviction_runs"])  # second compile was free

    def test_cache_invalidated_on_mutation(self):
        m3 = v3.IndexedContextWindowManager(100)
        fill(m3)
        m3.compile()
        m3.add_segment("fresh tool schema", Priority.TOOL_DEF, "t2")
        m3.compile()
        self.assertEqual(2, m3.operation_counts()["eviction_runs"])
        self.assertTrue(m3.remove_segment("t2"))
        self.assertFalse(m3.remove_segment("t2"))
        m3.compile()
        self.assertEqual(3, m3.operation_counts()["eviction_runs"])

    def test_tokenizer_called_once_per_add(self):
        tokenizer = CountingTokenizer()
        m3 = v3.IndexedContextWindowManager(100, tokenizer=tokenizer)
        fill(m3)
        m3.compile()
        m3.requires_summarization()
        m3.compile()
        self.assertEqual(6, tokenizer.calls)  # no re-tokenization on reads
        self.assertEqual(6, m3.operation_counts()["tokenizer_calls"])

    def test_cancel_raises_and_clears_cache(self):
        m3 = v3.IndexedContextWindowManager(100)
        fill(m3)
        m3.compile()
        m3.cancel()
        with self.assertRaises(asyncio.CancelledError):
            m3.compile()
        self.assertEqual(1, m3.operation_counts()["eviction_runs"])


if __name__ == '__main__':
    unittest.main()
