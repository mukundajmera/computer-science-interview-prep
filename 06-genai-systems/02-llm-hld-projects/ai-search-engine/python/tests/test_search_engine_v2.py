import importlib.util
import os
import unittest


def _load(name, relpath):
    path = os.path.abspath(os.path.join(os.path.dirname(__file__), relpath))
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


se = _load("search_engine_v2_tenant_caches", "../v2-extended/search_engine.py")

CORPUS = [
    se.Document(id="d1", text="The capital of France is Paris. Paris has a population of about 2.1 million people."),
    se.Document(id="d2", text="Python lists are mutable ordered sequences. Tuples are immutable ordered sequences."),
]


class CountingRetriever(se.Retriever):
    def __init__(self, inner):
        self.inner = inner
        self.calls = 0

    def retrieve(self, query, top_k):
        self.calls += 1
        return self.inner.retrieve(query, top_k)


class CountingDecomposer(se.Decomposer):
    def __init__(self):
        self.inner = se.RuleBasedDecomposer()
        self.calls = 0

    def decompose(self, query):
        self.calls += 1
        return self.inner.decompose(query)


class FlakyGenerator(se.Generator):
    def __init__(self):
        self.fail = True
        self.inner = se.FakeGroundedGenerator()

    def generate(self, query, contexts):
        if self.fail:
            raise se.SearchError("generation backend unavailable")
        return self.inner.generate(query, contexts)


def make(generator=None):
    embedder = se.CharFrequencyEmbedder()
    retriever = CountingRetriever(se.InMemoryHybridRetriever(CORPUS, embedder))
    decomposer = CountingDecomposer()
    engine = se.SearchOrchestrator(
        decomposer, retriever, se.OverlapReranker(), generator or se.FakeGroundedGenerator())
    return engine, retriever, decomposer


class TestTenantScopedCachesV2(unittest.TestCase):
    def test_same_tenant_repeat_hits_the_result_cache(self):
        engine, retriever, _ = make()
        first = engine.search("a", "capital of France")
        second = engine.search("a", "capital of France")
        self.assertFalse(first.cached)
        self.assertTrue(second.cached)
        self.assertEqual(first.answer, second.answer)
        self.assertEqual(retriever.calls, 1)

    def test_another_tenant_with_the_same_query_runs_the_pipeline_itself(self):
        engine, retriever, _ = make()
        engine.search("a", "capital of France")
        other = engine.search("b", "capital of France")
        self.assertFalse(other.cached)
        self.assertEqual(retriever.calls, 2)
        self.assertTrue(engine.search("a", "capital of France").cached)
        self.assertTrue(engine.search("b", "capital of France").cached)
        self.assertEqual(retriever.calls, 2)

    def test_the_decomposition_cache_is_per_tenant_too(self):
        engine, _, decomposer = make()
        engine.search("a", "capital of France")
        list(engine.stream_search("a", "capital of France"))
        self.assertEqual(decomposer.calls, 1)
        list(engine.stream_search("b", "capital of France"))
        self.assertEqual(decomposer.calls, 2)

    def test_tenant_id_is_required_and_trimmed(self):
        engine, retriever, _ = make()
        for bad in ("", "   "):
            with self.assertRaises(ValueError) as ctx:
                engine.search(bad, "capital of France")
            self.assertEqual(str(ctx.exception), "tenant_id cannot be empty")
            with self.assertRaises(ValueError) as ctx:
                list(engine.stream_search(bad, "capital of France"))
            self.assertEqual(str(ctx.exception), "tenant_id cannot be empty")
        engine.search(" a ", "capital of France")
        self.assertTrue(engine.search("a", "capital of France").cached)
        self.assertEqual(retriever.calls, 1)

    def test_the_query_is_still_validated_and_stripped(self):
        engine, retriever, _ = make()
        with self.assertRaises(ValueError) as ctx:
            engine.search("a", "   ")
        self.assertEqual(str(ctx.exception), "query cannot be empty")
        with self.assertRaises(ValueError):
            list(engine.stream_search("a", ""))
        engine.search("a", "  capital of France  ")
        self.assertTrue(engine.search("a", "capital of France").cached)

    def test_a_failed_search_is_not_cached_for_the_tenant(self):
        generator = FlakyGenerator()
        engine, _, _ = make(generator)
        failed = engine.search("a", "capital of France")
        self.assertEqual(failed.error, "generation backend unavailable")
        self.assertEqual(failed.answer, "")
        generator.fail = False
        retry = engine.search("a", "capital of France")
        self.assertIsNone(retry.error)
        self.assertFalse(retry.cached)
        self.assertIn("[1]", retry.answer)

    def test_cached_results_are_copies(self):
        engine, _, _ = make()
        engine.search("a", "capital of France")
        hit = engine.search("a", "capital of France")
        hit.sub_queries.append("junk")
        hit.sources.clear()
        again = engine.search("a", "capital of France")
        self.assertEqual(again.sub_queries, ["capital of France"])
        self.assertEqual(len(again.sources), 2)

    def test_streaming_matches_search_for_one_tenant(self):
        engine, _, _ = make()
        streamed = " ".join(engine.stream_search("a", "python tuples"))
        self.assertEqual(engine.search("a", "python tuples").answer, streamed)

    def test_stream_failure_is_a_terminal_error_token(self):
        engine, _, _ = make(FlakyGenerator())
        self.assertEqual(
            list(engine.stream_search("a", "capital of France")),
            ["[error: generation backend unavailable]"],
        )

    def test_stream_validates_and_strips_like_search(self):
        engine, _, decomposer = make()
        for bad in ("", "   "):
            with self.assertRaises(ValueError) as ctx:
                list(engine.stream_search("a", bad))
            self.assertEqual(str(ctx.exception), "query cannot be empty")
        list(engine.stream_search("a", "  capital of France  "))
        list(engine.stream_search("a", "capital of France"))
        self.assertEqual(decomposer.calls, 1)

    def test_tenants_sharing_a_first_letter_stay_separate(self):
        engine, retriever, decomposer = make()
        engine.search("acme", "capital of France")
        other = engine.search("apple", "capital of France")
        self.assertFalse(other.cached)
        self.assertEqual((retriever.calls, decomposer.calls), (2, 2))
        self.assertTrue(engine.search("acme", "capital of France").cached)
        self.assertTrue(engine.search("apple", "capital of France").cached)
        self.assertEqual((retriever.calls, decomposer.calls), (2, 2))

    def test_tenant_ids_are_case_sensitive(self):
        engine, retriever, decomposer = make()
        engine.search("Acme", "capital of France")
        again = engine.search("acme", "capital of France")
        self.assertFalse(again.cached)
        self.assertEqual((retriever.calls, decomposer.calls), (2, 2))

    def test_stream_trims_the_tenant_id_for_the_decomposition_cache(self):
        engine, _, decomposer = make()
        list(engine.stream_search(" acme ", "capital of France"))
        engine.search("acme", "capital of France")
        self.assertEqual(decomposer.calls, 1)

    def test_cached_decomposition_is_copied_in_and_out(self):
        engine, _, _ = make()
        first = engine._decompose("a", "capital of France")
        first.append("junk")
        second = engine._decompose("a", "capital of France")
        self.assertEqual(second, ["capital of France"])
        second.append("junk")
        third = engine._decompose("a", "capital of France")
        self.assertEqual(third, ["capital of France"])


if __name__ == "__main__":
    unittest.main()
