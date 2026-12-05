import importlib.util
import math
import os

import pytest

_HERE = os.path.dirname(os.path.abspath(__file__))
_PATH = os.path.join(_HERE, "..", "v2-extended", "inverted_index_search.py")
_SPEC = importlib.util.spec_from_file_location("inverted_index_search_v2", _PATH)
v2 = importlib.util.module_from_spec(_SPEC)
_SPEC.loader.exec_module(v2)
InvertedIndexSearch = v2.InvertedIndexSearch


def _engine(**kwargs):
    # Lengths 4, 2 and 6 give an average length of 4.
    eng = InvertedIndexSearch(**kwargs)
    eng.add_document(1, "a b c d")
    eng.add_document(2, "a a")
    eng.add_document(3, "x y z w v u")
    return eng


def test_bm25_scores_match_the_hand_worked_numbers():
    # N=3, df=2: idf = ln(1 + 1.5 / 2.5) = ln(1.6).
    idf = math.log(1.6)
    results = _engine().search("a", scoring="bm25")
    assert [d for d, _ in results] == [2, 1]
    # Doc 1: tf=1, len=avg, norm=1 -> idf * 2.2 / 2.2 = idf.
    assert results[1][1] == pytest.approx(idf)
    # Doc 2: tf=2, norm=0.25 + 0.75 * 0.5 = 0.625 -> idf * 4.4 / 2.75 = 1.6 * idf.
    assert results[0][1] == pytest.approx(1.6 * idf)


def test_default_scoring_is_the_v1_tfidf():
    results = _engine().search("a")
    assert [d for d, _ in results] == [2, 1]
    assert results[1][1] == pytest.approx(0.25 * (math.log(4 / 3) + 1.0))
    assert results == _engine().search("a", scoring="tfidf")


def test_bm25_term_frequency_saturates():
    eng = InvertedIndexSearch(b=0.0)
    eng.add_document(1, "a")
    eng.add_document(2, "a a")
    eng.add_document(3, "a a a a a a a a")
    eng.add_document(4, "z")
    scores = dict(eng.search("a", scoring="bm25"))
    # With b=0 the score is idf * tf * 2.2 / (tf + 1.2): doubling tf gives less than double.
    assert scores[2] < 2 * scores[1]
    assert scores[3] < 4 * scores[2]
    assert scores[3] < scores[1] * 2.2 / 1.0  # bounded by idf * (k1 + 1)


def test_length_norm_penalises_long_documents_only_when_b_is_positive():
    def run(b):
        eng = InvertedIndexSearch(b=b)
        eng.add_document(1, "a b")
        eng.add_document(2, "a b c d e f g h")
        eng.add_document(3, "q")
        return dict(eng.search("a", scoring="bm25"))

    flat = run(0.0)
    assert flat[1] == pytest.approx(flat[2])
    normed = run(1.0)
    assert normed[1] > normed[2]


def test_bm25_and_search_needs_every_term():
    results = _engine().search("a b", operator="AND", scoring="bm25")
    assert [d for d, _ in results] == [1]


def test_bm25_ties_break_on_doc_id_and_empty_query_is_empty():
    eng = InvertedIndexSearch()
    eng.add_document(5, "same words")
    eng.add_document(2, "same words")
    results = eng.search("same", scoring="bm25")
    assert [d for d, _ in results] == [2, 5]
    assert results[0][1] == results[1][1]
    assert eng.search("   ", scoring="bm25") == []
    assert eng.search("missing", scoring="bm25") == []


def test_unknown_scoring_and_bad_parameters_raise():
    with pytest.raises(ValueError):
        _engine().search("a", scoring="pagerank")
    with pytest.raises(ValueError):
        InvertedIndexSearch(k1=-0.1)
    with pytest.raises(ValueError):
        InvertedIndexSearch(b=1.5)
    with pytest.raises(ValueError):
        InvertedIndexSearch(b=-0.1)
    InvertedIndexSearch(k1=0.0, b=0.0)
    InvertedIndexSearch(k1=1.2, b=1.0)


def test_a_term_in_every_document_still_scores_above_zero():
    eng = InvertedIndexSearch()
    eng.add_document(1, "common")
    eng.add_document(2, "common")
    assert all(score > 0 for _, score in eng.search("common", scoring="bm25"))


def test_query_with_an_absent_term_scores_like_the_present_term_alone():
    eng = _engine()
    for scoring in ("tfidf", "bm25"):
        assert eng.search("a zzz", scoring=scoring) == eng.search("a", scoring=scoring)


def test_tokenizer_lowercases_and_strips_punctuation():
    eng = InvertedIndexSearch()
    eng.add_document(1, "Hello, WORLD!")
    assert [d for d, _ in eng.search("hello world", operator="AND", scoring="bm25")] == [1]
    assert [d for d, _ in eng.search("HELLO!!", scoring="bm25")] == [1]


def test_and_search_is_not_widened_by_a_doc_with_only_the_later_term():
    eng = _engine()
    eng.add_document(4, "b b b")
    assert [d for d, _ in eng.search("a b", operator="AND", scoring="bm25")] == [1]
    assert [d for d, _ in eng.search("a b", operator="AND")] == [1]


def test_equal_scores_sort_by_doc_id_not_insertion_order():
    eng = InvertedIndexSearch()
    eng.add_document(9, "same words")
    eng.add_document(2, "same words")
    eng.add_document(7, "same words")
    for scoring in ("tfidf", "bm25"):
        assert [d for d, _ in eng.search("same", scoring=scoring)] == [2, 7, 9]


def test_and_search_with_a_missing_term_is_empty_wherever_the_term_sits():
    eng = _engine()
    for scoring in ("tfidf", "bm25"):
        assert eng.search("a zzz", operator="AND", scoring=scoring) == []
        assert eng.search("a zzz b", operator="AND", scoring=scoring) == []
        assert eng.search("zzz a", operator="AND", scoring=scoring) == []


def test_custom_k1_changes_the_scores():
    idf = math.log(1.6)
    # k1 = 0: the term frequency part is 1 whatever tf is, so the score is just idf.
    flat = dict(_engine(k1=0.0).search("a", scoring="bm25"))
    assert flat[1] == pytest.approx(idf)
    assert flat[2] == pytest.approx(idf)
    # k1 = 2: doc 1 (norm 1) -> idf * 3 / 3; doc 2 (tf 2, norm 0.625) -> idf * 6 / 3.25.
    two = dict(_engine(k1=2.0).search("a", scoring="bm25"))
    assert two[1] == pytest.approx(idf)
    assert two[2] == pytest.approx(idf * 6 / 3.25)


def test_absent_query_term_contributes_zero_even_when_k1_is_zero():
    # Doc 1 lacks "x" (only doc 3 has it). With k1 = 0 the unguarded formula divides 0 by 0.
    eng = _engine(k1=0.0)
    scores = dict(eng.search("a x", scoring="bm25"))
    assert scores[1] == pytest.approx(math.log(1.6))
    assert scores[2] == pytest.approx(math.log(1.6))
    assert scores[3] == pytest.approx(math.log(1 + (3 - 1 + 0.5) / (1 + 0.5)))


def test_average_length_is_computed_from_the_corpus():
    eng = InvertedIndexSearch()
    eng.add_document(1, "a")
    eng.add_document(2, "b b")
    # Lengths 1 and 2, average 1.5. N=2, df=1: idf = ln(1 + 1.5 / 1.5) = ln 2.
    # Doc 1: tf=1, norm = 0.25 + 0.75 * (1 / 1.5) = 0.75 -> ln2 * 2.2 / (1 + 1.2 * 0.75).
    results = eng.search("a", scoring="bm25")
    assert results[0][1] == pytest.approx(math.log(2) * 2.2 / 1.9)


def test_lowercase_and_operator_works_with_bm25():
    eng = _engine()
    eng.add_document(4, "b b b")
    assert eng.search("a b", operator="and", scoring="bm25") == eng.search("a b", operator="AND", scoring="bm25")
    assert [d for d, _ in eng.search("a b", operator="and", scoring="bm25")] == [1]


def test_tfidf_or_scores_a_document_missing_one_query_term():
    eng = InvertedIndexSearch()
    eng.add_document(1, "a b")
    eng.add_document(2, "a c")
    # N=2: idf(a) = ln(3/3) + 1 = 1, idf(b) = ln(3/2) + 1.
    scores = dict(eng.search("b a"))
    assert scores[1] == pytest.approx(0.5 * 1.0 + 0.5 * (math.log(1.5) + 1.0))
    assert scores[2] == pytest.approx(0.5 * 1.0)


def test_results_are_ordered_by_descending_score_with_ids_out_of_order():
    eng = InvertedIndexSearch()
    eng.add_document(1, "a b b b")
    eng.add_document(2, "a b b b b b")
    eng.add_document(3, "a")
    for scoring in ("tfidf", "bm25"):
        assert [d for d, _ in eng.search("a", scoring=scoring)] == [3, 1, 2]


def test_lower_scoring_document_with_a_smaller_id_sorts_after_the_better_one():
    eng = InvertedIndexSearch()
    eng.add_document(17, "a")
    eng.add_document(2, "a b b b b")
    eng.add_document(3, "a b b b b b b b")
    for scoring in ("tfidf", "bm25"):
        assert [d for d, _ in eng.search("a", scoring=scoring)] == [17, 2, 3]
