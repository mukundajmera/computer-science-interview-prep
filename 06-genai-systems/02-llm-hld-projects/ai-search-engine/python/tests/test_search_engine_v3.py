import importlib.util
import os
import unittest


def _load(name, relpath):
    path = os.path.abspath(os.path.join(os.path.dirname(__file__), relpath))
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


se = _load("search_engine_v3_skip_decomposition", "../v3-optimized/search_engine.py")

CORPUS = [
    se.Document(id="d1", text="The capital of France is Paris. Paris has a population of about 2.1 million people."),
    se.Document(id="d2", text="Python lists are mutable ordered sequences. Tuples are immutable ordered sequences."),
]

COMPOUND = "What is the capital of France and what is its population"


class CountingDecomposer(se.Decomposer):
    def __init__(self):
        self.inner = se.RuleBasedDecomposer()
        self.calls = 0

    def decompose(self, query):
        self.calls += 1
        return self.inner.decompose(query)


class FailingGenerator(se.Generator):
    def generate(self, query, contexts):
        raise se.SearchError("generation backend unavailable")
        yield  # pragma: no cover


def make(generator=None, **kwargs):
    embedder = se.CharFrequencyEmbedder()
    decomposer = CountingDecomposer()
    engine = se.SearchOrchestrator(
        decomposer, se.InMemoryHybridRetriever(CORPUS, embedder), se.OverlapReranker(),
        generator or se.FakeGroundedGenerator(), **kwargs)
    return engine, decomposer


class TestSkipDecompositionV3(unittest.TestCase):
    def test_a_short_query_without_and_skips_the_decomposer(self):
        engine, decomposer = make()
        result = engine.search("What is the capital of France?")
        self.assertEqual(result.sub_queries, ["What is the capital of France"])
        self.assertEqual((decomposer.calls, engine.decomposition_skips, engine.decomposer_calls), (0, 1, 0))

    def test_a_compound_query_still_calls_the_decomposer(self):
        engine, decomposer = make()
        result = engine.search(COMPOUND)
        self.assertEqual(result.sub_queries, ["What is the capital of France", "what is its population"])
        self.assertEqual((decomposer.calls, engine.decomposition_skips, engine.decomposer_calls), (1, 0, 1))

    def test_the_token_limit_is_inclusive(self):
        engine, decomposer = make()
        engine.search("one two three four five six seven eight")
        self.assertEqual((decomposer.calls, engine.decomposition_skips), (0, 1))
        engine.search("one two three four five six seven eight nine")
        self.assertEqual((decomposer.calls, engine.decomposition_skips), (1, 1))

    def test_the_skipped_path_matches_the_rule_based_decomposer(self):
        engine, _ = make()
        rule = se.RuleBasedDecomposer()
        for query in ["capital of France", "who designed it?", "python tuples.", "?", "  spaced out  "]:
            query = query.strip()
            self.assertEqual(engine._decompose(query), rule.decompose(query), query)

    def test_a_long_query_is_decomposed_once_then_cached(self):
        engine, decomposer = make()
        long_query = "one two three four five six seven eight nine ten"
        list(engine.stream_search(long_query))
        list(engine.stream_search(long_query))
        self.assertEqual(decomposer.calls, 1)

    def test_skips_are_counted_per_uncached_call(self):
        engine, decomposer = make()
        list(engine.stream_search("capital of France"))
        list(engine.stream_search("capital of France"))
        self.assertEqual((decomposer.calls, engine.decomposition_skips), (0, 2))
        engine.search("capital of France")
        engine.search("capital of France")
        self.assertEqual(engine.decomposition_skips, 3)

    def test_the_limit_can_be_changed_and_must_not_be_negative(self):
        engine, decomposer = make(simple_max_tokens=0)
        engine.search("capital")
        self.assertEqual((decomposer.calls, engine.decomposition_skips), (1, 0))
        with self.assertRaises(ValueError) as ctx:
            make(simple_max_tokens=-1)
        self.assertEqual(str(ctx.exception), "simple_max_tokens cannot be negative")

    def test_skipping_does_not_change_the_answer(self):
        fast, _ = make()
        slow, _ = make(simple_max_tokens=0)
        a = fast.search("capital of France")
        b = slow.search("capital of France")
        self.assertEqual((a.answer, [d.id for d in a.sources], a.sub_queries),
                         (b.answer, [d.id for d in b.sources], b.sub_queries))

    def test_and_is_detected_case_insensitively(self):
        engine, decomposer = make()
        engine.search("salt AND pepper")
        engine.search("salt and pepper")
        self.assertEqual((decomposer.calls, engine.decomposition_skips), (2, 0))

    def test_failure_and_empty_query_behave_like_v1(self):
        engine, _ = make(FailingGenerator())
        result = engine.search("capital of France")
        self.assertEqual((result.error, result.answer), ("generation backend unavailable", ""))
        self.assertEqual(list(engine.stream_search("capital of France")), ["[error: generation backend unavailable]"])
        with self.assertRaises(ValueError):
            engine.search("   ")

    def test_stream_validates_and_strips_like_search(self):
        engine, decomposer = make(simple_max_tokens=0)
        for bad in ("", "   "):
            with self.assertRaises(ValueError) as ctx:
                list(engine.stream_search(bad))
            self.assertEqual(str(ctx.exception), "query cannot be empty")
        list(engine.stream_search("  capital of France  "))
        list(engine.stream_search("capital of France"))
        self.assertEqual(decomposer.calls, 1)

    def test_search_strips_and_flags_cached_results(self):
        engine, _ = make()
        first = engine.search("  capital of France  ")
        second = engine.search("capital of France")
        self.assertFalse(first.cached)
        self.assertTrue(second.cached)
        self.assertEqual(second.answer, first.answer)
        self.assertEqual(engine.decomposition_skips, 1)

    def test_a_space_before_the_question_mark_is_trimmed_like_the_decomposer(self):
        engine, _ = make()
        result = engine.search("what is paris ?")
        self.assertEqual(result.sub_queries, ["what is paris"])
        self.assertEqual(result.sub_queries, se.RuleBasedDecomposer().decompose("what is paris ?"))
        self.assertEqual(engine._decompose("what is paris ?."), ["what is paris"])

    def test_and_glued_to_punctuation_still_counts_as_and(self):
        engine, decomposer = make()
        for query in ("rock-and-roll", "pros and, cons", "salt (and) pepper"):
            engine.search(query)
        self.assertEqual((decomposer.calls, engine.decomposition_skips), (3, 0))

    def test_cached_decomposition_is_copied_in_and_out(self):
        engine, _ = make()
        first = engine._decompose(COMPOUND)
        first.append("junk")
        second = engine._decompose(COMPOUND)
        self.assertEqual(second, ["What is the capital of France", "what is its population"])
        second.append("junk")
        self.assertEqual(len(engine._decompose(COMPOUND)), 2)


if __name__ == "__main__":
    unittest.main()
