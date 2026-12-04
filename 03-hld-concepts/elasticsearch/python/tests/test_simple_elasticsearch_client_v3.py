"""Tests for the v3 search client: ranked search (inherited from v2) read from an inverted index.
The module is loaded under its own name so these tests never exercise another version."""
import importlib.util
import os
import sys
import unittest

_PATH = os.path.join(os.path.dirname(__file__), "..", "v3-optimized", "simple_elasticsearch_client.py")
_spec = importlib.util.spec_from_file_location("simple_elasticsearch_client_v3", _PATH)
_module = importlib.util.module_from_spec(_spec)
sys.modules[_spec.name] = _module
_spec.loader.exec_module(_module)
SimpleElasticsearchClient = _module.SimpleElasticsearchClient
Document = _module.Document
tokenize = _module.tokenize
TITLE_WEIGHT = _module.TITLE_WEIGHT


def ids(documents):
    return [document.id for document in documents]


class TestRankedSearchV3(unittest.TestCase):
    def setUp(self):
        self.client = SimpleElasticsearchClient()

    def add(self, doc_id, title, body, tags=None):
        self.client.index(Document(doc_id, title, body, tags or set()))

    def test_tokenize_lowercases_and_splits_on_anything_but_letters_and_digits(self):
        self.assertEqual(["cache", "aside", "v2", "ok"], tokenize("Cache-Aside, v2!  OK"))
        self.assertEqual([], tokenize(" -- "))

    def test_documents_are_immutable(self):
        document = Document("1", "t", "b")
        with self.assertRaises(Exception):
            document.title = "other"

    def test_title_weight_is_two(self):
        self.assertEqual(2, TITLE_WEIGHT)

    def test_v1_text_search_and_tag_filter_still_work(self):
        self.add("1", "Search Engine", "Inverted indexes", {"search"})
        self.add("2", "Cache", "Redis", set())
        self.assertEqual(["1"], ids(self.client.search_text("INVERTED")))
        self.assertEqual(["1"], ids(self.client.search_text("engi")))
        self.assertEqual(["1"], ids(self.client.filter_by_tag("search")))
        self.assertEqual([], ids(self.client.filter_by_tag("none")))

    def test_more_occurrences_rank_first(self):
        self.add("1", "Guide", "search")
        self.add("2", "Guide", "search search search")
        self.add("3", "Guide", "search search")
        self.assertEqual(["2", "3", "1"], ids(self.client.search_ranked("search")))

    def test_a_title_match_counts_double_a_body_match(self):
        self.add("1", "Other", "search search")
        self.add("2", "Search", "other")
        self.add("3", "Other", "search")
        self.assertEqual(["1", "2", "3"], ids(self.client.search_ranked("search")))
        self.add("4", "Search search", "x")
        self.assertEqual(["4", "1", "2", "3"], ids(self.client.search_ranked("search")))

    def test_equal_scores_keep_index_order(self):
        for doc_id in ("a", "b", "c", "d"):
            self.add(doc_id, "x", "search")
        self.assertEqual(["a", "b", "c", "d"], ids(self.client.search_ranked("search")))

    def test_distinct_query_words_add_up(self):
        self.add("1", "x", "cache")
        self.add("2", "x", "cache index")
        self.add("3", "x", "index")
        self.assertEqual(["2", "1", "3"], ids(self.client.search_ranked("cache index")))
        self.assertEqual(["2", "1", "3"], ids(self.client.search_ranked("index cache")))

    def test_a_repeated_query_word_counts_once(self):
        self.add("1", "x", "cache cache")
        self.add("2", "x", "cache index index")
        self.assertEqual(["2", "1"], ids(self.client.search_ranked("cache index index index")))
        self.assertEqual(["1", "2"], ids(self.client.search_ranked("cache cache cache")))
        self.add("3", "x", "index index index")
        self.assertEqual(["2", "3", "1"], ids(self.client.search_ranked("cache cache index")))

    def test_matching_is_whole_word_and_case_insensitive(self):
        self.add("1", "Searching", "searches")
        self.add("2", "SEARCH", "x")
        self.assertEqual(["2"], ids(self.client.search_ranked("search")))
        self.assertEqual(["2"], ids(self.client.search_ranked("Search")))
        self.assertEqual(["2"], ids(self.client.search_ranked("search!")))

    def test_digits_are_words(self):
        self.add("1", "x", "http2 and 3")
        self.assertEqual(["1"], ids(self.client.search_ranked("3")))
        self.assertEqual([], ids(self.client.search_ranked("http")))

    def test_documents_without_a_match_are_left_out(self):
        self.add("1", "x", "cache")
        self.assertEqual([], ids(self.client.search_ranked("missing")))
        self.assertEqual([], ids(self.client.search_ranked("")))
        self.assertEqual([], ids(self.client.search_ranked("  !! ")))
        self.assertEqual([], ids(SimpleElasticsearchClient().search_ranked("cache")))

    def test_search_sees_documents_indexed_after_an_earlier_search(self):
        self.add("1", "x", "cache")
        self.assertEqual(["1"], ids(self.client.search_ranked("cache")))
        self.add("2", "cache", "x")
        self.assertEqual(["2", "1"], ids(self.client.search_ranked("cache")))

    def test_the_same_id_indexed_twice_is_two_documents(self):
        self.add("1", "x", "cache")
        self.add("1", "x", "cache cache")
        self.assertEqual(2, len(self.client.search_ranked("cache")))
        self.assertEqual("cache cache", self.client.search_ranked("cache")[0].body)

    def test_document_frequency_counts_documents_not_occurrences(self):
        self.add("1", "Search search", "search search")
        self.add("2", "x", "search")
        self.add("3", "x", "other")
        self.assertEqual(2, self.client.document_frequency("search"))
        self.assertEqual(1, self.client.document_frequency("other"))
        self.assertEqual(0, self.client.document_frequency("missing"))
        self.assertEqual(2, self.client.document_frequency("SEARCH"))

    def test_document_frequency_follows_later_indexing(self):
        self.assertEqual(0, self.client.document_frequency("cache"))
        self.add("1", "x", "cache")
        self.assertEqual(1, self.client.document_frequency("cache"))
        self.add("2", "Cache", "x")
        self.assertEqual(2, self.client.document_frequency("cache"))

    def test_title_and_body_scores_are_summed_per_term(self):
        self.add("1", "cache", "cache")
        self.add("2", "cache", "x")
        self.add("3", "x", "cache cache cache cache")
        self.assertEqual(["3", "1", "2"], ids(self.client.search_ranked("cache")))


if __name__ == "__main__":
    unittest.main()
