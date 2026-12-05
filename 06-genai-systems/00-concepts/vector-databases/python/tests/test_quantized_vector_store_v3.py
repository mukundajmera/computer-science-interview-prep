import importlib.util
import os

import pytest

_HERE = os.path.dirname(os.path.abspath(__file__))
_PATH = os.path.join(_HERE, "..", "v3-optimized", "quantized_vector_store.py")
_SPEC = importlib.util.spec_from_file_location("quantized_vector_store_v3", _PATH)
v3 = importlib.util.module_from_spec(_SPEC)
_SPEC.loader.exec_module(v3)
QuantizedVectorStore = v3.QuantizedVectorStore


def _unit(rerank_factor=4, dimension=1):
    # lo=0, hi=255 gives step 1.0, so codes are plain rounding
    return QuantizedVectorStore(dimension, lo=0.0, hi=255.0, rerank_factor=rerank_factor)


def test_encode_rounds_half_up_and_clamps_to_the_byte_range():
    s = _unit(dimension=5)
    assert s.encode([10.4, 10.5, -3.0, 300.0, 255.0]) == [10, 11, 0, 255, 255]
    assert s.decode([10, 11, 0, 255, 255]) == [10.0, 11.0, 0.0, 255.0, 255.0]


def test_step_follows_the_range():
    s = QuantizedVectorStore(1, lo=-1.0, hi=1.0)
    assert s.encode([-1.0]) == [0]
    assert s.encode([1.0]) == [255]
    assert s.encode([0.0]) == [128]
    assert s.decode([255]) == pytest.approx([1.0])


def test_codes_take_one_eighth_of_the_float_bytes():
    s = _unit(dimension=3)
    s.add("a", [1.0, 2.0, 3.0])
    s.add("b", [4.0, 5.0, 6.0])
    assert s.code_bytes() == 6
    assert s.float_bytes() == 48


def test_rerank_factor_one_can_keep_the_wrong_neighbor_and_two_fixes_it():
    # a=10.1 and z=10.4 share code 10, so the code distances tie and the id breaks the tie
    for factor, expected_id, reranked in [(1, "a", 1), (2, "z", 2)]:
        s = _unit(rerank_factor=factor)
        s.add("a", [10.1])
        s.add("z", [10.4])
        best = s.search([10.4], top_k=1)[0]
        assert best[0] == expected_id
        assert s.last_reranked == reranked
    assert best[1] == pytest.approx(0.0)


def test_returned_distance_is_exact_not_quantized():
    s = _unit()
    s.add("a", [10.4])
    assert s.search([12.0], top_k=1)[0][1] == pytest.approx(1.6 ** 2)


def test_shortlist_size_is_top_k_times_rerank_factor():
    s = _unit(rerank_factor=3)
    for i in range(10):
        s.add("v%d" % i, [float(i)])
    result = s.search([0.0], top_k=2)
    assert [r[0] for r in result] == ["v0", "v1"]
    assert s.last_reranked == 6


def test_the_shortlist_is_the_best_codes_not_the_first_inserted():
    s = _unit(rerank_factor=1)
    s.add("far", [200.0])
    s.add("near", [1.0])
    assert s.search([0.0], top_k=1)[0][0] == "near"


def test_stored_vector_is_copied_and_nothing_reranked_before_a_search():
    s = _unit()
    assert s.last_reranked == 0
    vec = [10.4]
    s.add("a", vec)
    vec[0] = 99.0
    assert s.search([10.4], top_k=1)[0][1] == pytest.approx(0.0)


def test_filters_and_delete():
    s = _unit()
    s.add("a", [1.0], {"tag": "x"})
    s.add("b", [2.0], {"tag": "y"})
    assert [r[0] for r in s.search([1.0], top_k=5, filters={"tag": "y"})] == ["b"]
    assert s.delete("b") is True
    assert s.delete("b") is False
    assert s.size() == 1
    assert s.search([1.0], filters={"tag": "y"}) == []


def test_validation():
    with pytest.raises(ValueError, match="dimension must be at least 1"):
        QuantizedVectorStore(0)
    with pytest.raises(ValueError, match="hi must be greater than lo"):
        QuantizedVectorStore(1, lo=1.0, hi=1.0)
    with pytest.raises(ValueError, match="rerank_factor must be at least 1"):
        QuantizedVectorStore(1, rerank_factor=0)
    s = _unit(dimension=2)
    s.add("a", [1.0, 1.0])
    with pytest.raises(ValueError, match="Vector must have 2 dimensions, got 1"):
        s.add("b", [1.0])
    with pytest.raises(ValueError, match="Vector with id 'a' already exists"):
        s.add("a", [2.0, 2.0])
    with pytest.raises(ValueError, match="Query vector must have 2 dimensions"):
        s.search([1.0])
    with pytest.raises(ValueError, match="top_k must be at least 1"):
        s.search([1.0, 1.0], top_k=0)


def test_the_code_stage_alone_finds_the_nearest_when_codes_are_fine_enough():
    s = QuantizedVectorStore(1, rerank_factor=1)  # default range -1..1
    s.add("a", [-0.9])
    s.add("b", [0.0])
    s.add("c", [0.9])
    best = s.search([0.05], top_k=1)
    assert best[0][0] == "b"
    assert best[0][1] == pytest.approx(0.0025)
    assert s.last_reranked == 1


def test_returned_metadata_is_the_stored_copy():
    s = _unit()
    meta = {"k": "v"}
    s.add("a", [1.0], meta)
    meta["k"] = "changed"
    assert s.search([1.0])[0][2] == {"k": "v"}


def test_defaults_range_rerank_factor_and_top_k():
    s = QuantizedVectorStore(1)
    assert s.lo == -1.0
    assert s.step == pytest.approx(2.0 / 255)
    assert s.rerank_factor == 4
    for i in range(30):
        s.add("v%02d" % i, [i / 100.0])
    assert [r[0] for r in s.search([0.0])] == ["v00", "v01", "v02", "v03", "v04"]
    assert s.last_reranked == 20


def test_equal_distances_break_ties_on_id_in_both_stages():
    s = _unit(rerank_factor=1)
    s.add("z", [5.0])
    s.add("a", [5.0])
    assert [r[0] for r in s.search([5.0], top_k=1)] == ["a"]
    s2 = _unit(rerank_factor=2)
    s2.add("z", [5.0])
    s2.add("a", [5.0])
    assert [r[0] for r in s2.search([5.0], top_k=2)] == ["a", "z"]


def test_filters_with_several_keys_must_all_match():
    s = _unit()
    s.add("a", [0.0], {"g": 1, "h": 0})
    s.add("b", [1.0], {"g": 1, "h": 1})
    assert [r[0] for r in s.search([0.0], filters={"g": 1, "h": 1})] == ["b"]
    assert [r[0] for r in s.search([0.0], filters={"g": 1})] == ["a", "b"]


def test_exact_stage_ties_break_on_id_even_when_codes_differ():
    # b=9.5 and a=10.5 are both 0.25 from 10.0 but encode to 10 and 11, so the shortlist order is b, a
    s = _unit(rerank_factor=2)
    s.add("b", [9.5])
    s.add("a", [10.5])
    assert [r[0] for r in s.search([10.0], top_k=2)] == ["a", "b"]
    # d2 and e4 are 0.125 from 0.75, and the code stage ranks e4 first
    s = QuantizedVectorStore(1, lo=0.0, hi=1.0, rerank_factor=2)
    s.add("e4", [0.875])
    s.add("d2", [0.625])
    result = s.search([0.75], top_k=2)
    assert [r[0] for r in result] == ["d2", "e4"]
    assert [r[1] for r in result] == [0.015625, 0.015625]  # squared distance
