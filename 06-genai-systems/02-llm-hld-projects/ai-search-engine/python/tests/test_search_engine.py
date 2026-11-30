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


se = _load("search_engine_v1", "../v1-basic/search_engine.py")


CORPUS = [
    se.Document(id="d1", text="The capital of France is Paris. Paris has "
                              "a population of about 2.1 million people.",
                url="https://example.test/france"),
    se.Document(id="d2", text="Python lists are mutable ordered sequences. "
                              "Tuples are immutable ordered sequences.",
                url="https://example.test/python"),
    se.Document(id="d3", text="The Eiffel Tower is located in Paris and was "
                              "completed in 1889 for the exposition.",
                url="https://example.test/eiffel"),
    se.Document(id="d4", text="Banana bread recipes usually need ripe "
                              "bananas, flour, sugar, and eggs.",
                url="https://example.test/banana"),
]


def make_orchestrator(generator=None, corpus=CORPUS):
    embedder = se.CharFrequencyEmbedder()
    return se.SearchOrchestrator(
        decomposer=se.RuleBasedDecomposer(),
        retriever=se.InMemoryHybridRetriever(corpus, embedder),
        reranker=se.OverlapReranker(),
        generator=generator if generator is not None else se.FakeGroundedGenerator())


class FailingGenerator(se.Generator):
    def generate(self, query, contexts):
        raise se.SearchError("generation backend unavailable")
        yield  # pragma: no cover - keeps this a generator function


class TestSearchEngineV1(unittest.TestCase):
    def test_main_path_answer_with_citations_and_sources(self):
        orchestrator = make_orchestrator()
        result = orchestrator.search("What is the capital of France?")
        self.assertIsNone(result.error)
        self.assertFalse(result.cached)
        self.assertEqual(["What is the capital of France"], result.sub_queries)
        # Sources capped at the reranker's Top-N and citations map to them.
        self.assertLessEqual(len(result.sources), se.RERANK_TOP_N)
        self.assertGreater(len(result.sources), 0)
        self.assertIn("[1]", result.answer)
        # The top source is a France document, not the banana recipe.
        self.assertIn(result.sources[0].id, {"d1", "d3"})
        self.assertNotIn("banana", result.sources[0].text)

    def test_decomposition_splits_compound_query_and_caps_at_five(self):
        decomposer = se.RuleBasedDecomposer()
        subs = decomposer.decompose(
            "What is the capital of France and what is its population "
            "and when was the Eiffel Tower built and who designed it "
            "and where is it located and which river crosses Paris")
        self.assertLessEqual(len(subs), se.MAX_SUB_QUERIES)
        self.assertGreater(len(subs), 1)

    def test_exact_query_cache(self):
        orchestrator = make_orchestrator()
        first = orchestrator.search("python list or tuple")
        second = orchestrator.search("python list or tuple")
        self.assertFalse(first.cached)
        self.assertTrue(second.cached)
        self.assertEqual(first.answer, second.answer)

    def test_streaming_matches_search_answer(self):
        orchestrator = make_orchestrator()
        query = "what are python tuples"
        streamed = " ".join(orchestrator.stream_search(query))
        self.assertEqual(orchestrator.search(query).answer, streamed)

    def test_no_relevant_context_gives_honest_answer(self):
        class EmptyRetriever(se.Retriever):
            def retrieve(self, query, top_k):
                return []

        embedder = se.CharFrequencyEmbedder()
        orchestrator = se.SearchOrchestrator(
            decomposer=se.RuleBasedDecomposer(),
            retriever=EmptyRetriever(),
            reranker=se.OverlapReranker(),
            generator=se.FakeGroundedGenerator())
        result = orchestrator.search("something with no documents")
        self.assertIsNone(result.error)
        self.assertEqual([], result.sources)
        self.assertIn("don't have enough information", result.answer)
        self.assertNotIn("[1]", result.answer)

    def test_failure_path_generator_error_surfaces_cleanly(self):
        orchestrator = make_orchestrator(generator=FailingGenerator())
        result = orchestrator.search("What is the capital of France?")
        self.assertEqual("generation backend unavailable", result.error)
        self.assertEqual("", result.answer)
        # Streaming surfaces the same failure as a terminal error token.
        tokens = list(orchestrator.stream_search("What is the capital of France?"))
        self.assertEqual(["[error: generation backend unavailable]"], tokens)

    def test_empty_query_rejected(self):
        orchestrator = make_orchestrator()
        with self.assertRaises(ValueError):
            orchestrator.search("   ")

    def test_retriever_ranks_keyword_match_first(self):
        embedder = se.CharFrequencyEmbedder()
        retriever = se.InMemoryHybridRetriever(CORPUS, embedder)
        top = retriever.retrieve("banana bread recipe", top_k=2)
        self.assertEqual("d4", top[0].document.id)
        self.assertLessEqual(len(top), 2)


if __name__ == '__main__':
    unittest.main()
