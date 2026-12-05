import importlib.util
import os

import pytest

_HERE = os.path.dirname(os.path.abspath(__file__))


def _load(name, folder, filename):
    spec = importlib.util.spec_from_file_location(name, os.path.join(_HERE, "..", folder, filename))
    mod = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(mod)
    return mod


v3 = _load("sharded_search_v3", "v3-optimized", "sharded_search.py")
v1 = _load("inverted_index_search_v1_oracle", "v1-simple", "inverted_index_search.py")

DOCS = {
    1: "the quick brown fox",
    2: "quick quick dog",
    3: "lazy dog",
    4: "fox and dog and fox",
    5: "nothing here",
    6: "brown dog",
    7: "quick brown dog jumps",
}


def _sharded(n, docs=DOCS):
    eng = v3.ShardedSearch(n)
    for doc_id, text in docs.items():
        eng.add_document(doc_id, text)
    return eng


def _single():
    eng = v1.InvertedIndexSearch()
    for doc_id, text in DOCS.items():
        eng.add_document(doc_id, text)
    return eng


def test_results_match_the_single_index_for_every_shard_count():
    oracle = _single()
    for shards in (1, 2, 3, 7, 20):
        eng = _sharded(shards)
        for query, op in (("quick dog", "OR"), ("dog fox", "AND"), ("dog", "OR"), ("quick brown dog", "AND")):
            got = eng.search(query, op, top_k=100)
            want = oracle.search(query, op)
            assert [d for d, _ in got] == [d for d, _ in want], (shards, query, op)
            for (_, a), (_, b) in zip(got, want):
                assert a == pytest.approx(b, abs=1e-12)


def test_documents_are_routed_by_doc_id_modulo_shard_count():
    eng = _sharded(3)
    assert [eng.shard_for(i) for i in range(1, 8)] == [1, 2, 0, 1, 2, 0, 1]
    assert sorted(eng.shards[0].doc_lengths) == [3, 6]
    assert sorted(eng.shards[1].doc_lengths) == [1, 4, 7]
    assert sorted(eng.shards[2].doc_lengths) == [2, 5]
    assert len(eng) == 7


def test_top_k_keeps_the_best_results_across_shards():
    eng = _sharded(3)
    full = eng.search("dog", top_k=100)
    assert len(full) == 5
    for k in (1, 2, 3):
        assert eng.search("dog", top_k=k) == full[:k]


def test_score_does_not_depend_on_which_shard_holds_the_document():
    # Same text under ids that land on different shards: identical global idf and score.
    eng = v3.ShardedSearch(3)
    eng.add_document(3, "red apple")
    eng.add_document(4, "red apple")
    eng.add_document(5, "red apple")
    eng.add_document(6, "green pear")
    results = eng.search("apple")
    assert [d for d, _ in results] == [3, 4, 5]
    assert results[0][1] == results[1][1] == results[2][1]


def test_equal_scores_across_shards_sort_by_doc_id():
    eng = v3.ShardedSearch(4)
    for doc_id in (9, 2, 7, 4):
        eng.add_document(doc_id, "same words")
    assert [d for d, _ in eng.search("same")] == [2, 4, 7, 9]
    assert [d for d, _ in eng.search("same", top_k=2)] == [2, 4]


def test_and_needs_every_term_and_missing_terms_return_nothing():
    eng = _sharded(3)
    assert [d for d, _ in eng.search("quick dog", "AND")] == [2, 7]
    assert eng.search("quick zzz", "AND") == []
    assert eng.search("zzz") == []
    assert eng.search("   ") == []
    assert [d for d, _ in eng.search("dog zzz")] == [d for d, _ in eng.search("dog")]


def test_re_adding_a_document_replaces_its_old_terms():
    eng = _sharded(3)
    eng.add_document(3, "sunny beach")
    assert len(eng) == 7
    assert 3 not in [d for d, _ in eng.search("lazy")]
    assert [d for d, _ in eng.search("beach")] == [3]
    assert eng.shards[0].doc_lengths[3] == 2


def test_duplicate_query_terms_count_once():
    eng = _sharded(3)
    assert eng.search("dog dog") == eng.search("dog")


def test_invalid_arguments_raise():
    with pytest.raises(ValueError):
        v3.ShardedSearch(0)
    with pytest.raises(ValueError):
        _sharded(2).search("dog", top_k=0)


def test_scores_match_the_hand_worked_tfidf_on_any_shard_count():
    import math
    # N=7, df("fox")=2: idf = ln(8/3) + 1. Doc 4 has fox twice in 5 terms, doc 1 once in 4.
    idf = math.log(8 / 3) + 1.0
    for shards in (1, 3):
        results = _sharded(shards).search("fox")
        assert [d for d, _ in results] == [4, 1]
        assert results[0][1] == pytest.approx(2 / 5 * idf)
        assert results[1][1] == pytest.approx(1 / 4 * idf)


def test_tokenizer_lowercases_and_strips_punctuation():
    eng = v3.ShardedSearch(2)
    eng.add_document(1, "Hello, WORLD!")
    assert [d for d, _ in eng.search("hello world", "AND")] == [1]
    assert [d for d, _ in eng.search("HELLO!!")] == [1]


def test_ties_inside_one_shard_sort_by_doc_id():
    eng = v3.ShardedSearch(1)
    for doc_id in (9, 2, 7):
        eng.add_document(doc_id, "same words")
    assert [d for d, _ in eng.search("same")] == [2, 7, 9]
    assert [d for d, _ in eng.search("same", top_k=2)] == [2, 7]


def test_negative_doc_ids_route_to_a_valid_shard():
    eng = v3.ShardedSearch(3)
    assert eng.shard_for(-1) == 2
    eng.add_document(-1, "neg doc")
    assert [d for d, _ in eng.search("neg")] == [-1]


def test_re_adding_a_document_keeps_the_terms_other_documents_still_use():
    eng = v3.ShardedSearch(1)
    eng.add_document(1, "a b")
    eng.add_document(2, "a c")
    eng.add_document(1, "a")
    assert [d for d, _ in eng.search("a")] == [1, 2]
    assert [d for d, _ in eng.search("c")] == [2]
    assert eng.search("b") == []


def test_re_adding_keeps_the_other_documents_findable_for_a_shared_term():
    eng = _sharded(3)
    eng.add_document(3, "sunny beach")
    assert sorted(d for d, _ in eng.search("dog", top_k=100)) == [2, 4, 6, 7]


def test_top_k_orders_by_descending_score_inside_one_shard():
    eng = v3.ShardedSearch(1)
    eng.add_document(1, "a b b b")
    eng.add_document(2, "a")
    eng.add_document(3, "a b b b b b")
    assert [d for d, _ in eng.search("a", top_k=1)] == [2]
    assert [d for d, _ in eng.search("a", top_k=2)] == [2, 1]


def test_default_shard_count_is_three():
    eng = v3.ShardedSearch()
    assert len(eng.shards) == 3
    assert [eng.shard_for(i) for i in (3, 4, 5)] == [0, 1, 2]


def test_lowercase_and_operator_matches_uppercase():
    eng = _sharded(3)
    assert eng.search("quick dog", "and") == eng.search("quick dog", "AND")
    assert [d for d, _ in eng.search("quick dog", "and")] == [2, 7]
