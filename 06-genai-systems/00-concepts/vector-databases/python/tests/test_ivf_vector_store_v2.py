import importlib.util
import os

import pytest

_HERE = os.path.dirname(os.path.abspath(__file__))
_PATH = os.path.join(_HERE, "..", "v2-extended", "ivf_vector_store.py")
_SPEC = importlib.util.spec_from_file_location("ivf_vector_store_v2", _PATH)
v2 = importlib.util.module_from_spec(_SPEC)
_SPEC.loader.exec_module(v2)
IVFVectorStore = v2.IVFVectorStore


def _four():
    store = IVFVectorStore(dimension=2, nlist=2, nprobe=1)
    slots = [store.add(i, v) for i, v in [("a", [0.0, 0.0]), ("b", [10.0, 10.0]), ("c", [1.0, 0.0]), ("d", [9.0, 10.0])]]
    return store, slots


def test_first_nlist_vectors_seed_the_centroids_and_the_rest_join_the_nearest():
    store, slots = _four()
    assert slots == [0, 1, 0, 1]
    assert store.list_sizes() == [2, 2]
    assert store.size() == 4


def test_probing_one_list_scans_half_the_vectors_and_exact_scans_all():
    store, _ = _four()
    assert store.search([0.5, 0.0], top_k=2) == [("a", 0.25, {}), ("c", 0.25, {})]
    assert store.last_scanned == 2
    assert store.search_exact([0.5, 0.0], top_k=2) == [("a", 0.25, {}), ("c", 0.25, {})]
    assert store.last_scanned == 4


def _split():
    store = IVFVectorStore(dimension=1, nlist=2, nprobe=1)
    slots = [store.add(i, [x]) for i, x in [("a", 0.0), ("b", 10.0), ("c", 4.0), ("e", 6.0), ("f", 5.2)]]
    assert slots == [0, 1, 0, 1, 1]
    return store


def test_a_neighbor_in_an_unscanned_list_is_missed_until_nprobe_grows():
    store = _split()
    # query 5.0 is 25 away from both centroids; the tie goes to list 0
    assert store.search([5.0], top_k=1)[0][0] == "c"
    assert store.search([5.0], top_k=1)[0][1] == 1.0
    assert store.last_scanned == 2
    best = store.search([5.0], top_k=1, nprobe=2)[0]
    assert best[0] == "f"
    assert best[1] == pytest.approx(0.04)
    assert store.last_scanned == 5
    assert store.search_exact([5.0], top_k=1)[0][0] == "f"


def test_equal_distances_sort_by_id():
    store = IVFVectorStore(dimension=1, nlist=1)
    store.add("y", [1.0])
    store.add("x", [-1.0])
    assert [r[0] for r in store.search([0.0], top_k=2)] == ["x", "y"]


def test_filters_apply_before_ranking_and_before_counting():
    store = IVFVectorStore(dimension=1, nlist=1)
    store.add("a", [0.0], {"tag": "x"})
    store.add("b", [1.0], {"tag": "y"})
    store.add("c", [2.0], {"tag": "y"})
    assert store.search([0.0], top_k=5, filters={"tag": "y"}) == [("b", 1.0, {"tag": "y"}), ("c", 4.0, {"tag": "y"})]
    assert store.last_scanned == 2
    assert store.search([0.0], filters={"tag": "none"}) == []


def test_delete_removes_from_its_list_and_keeps_the_centroid():
    store, _ = _four()
    assert store.delete("a") is True
    assert store.delete("a") is False
    assert store.list_sizes() == [1, 2]
    assert store.add("g", [0.2, 0.0]) == 0
    assert [r[0] for r in store.search_exact([0.0, 0.0], top_k=2)] == ["g", "c"]


def test_stored_vector_and_centroid_are_copied_on_add():
    store = IVFVectorStore(dimension=1, nlist=2)
    vec = [3.0]
    store.add("a", vec)
    vec[0] = 99.0
    assert store.search([3.0])[0][1] == 0.0
    store.add("b", [10.0])
    assert store.add("c", [4.0]) == 0  # centroid 0 is still 3.0, not 99.0


def test_nothing_is_scanned_before_the_first_search():
    assert IVFVectorStore(dimension=1).last_scanned == 0


def test_validation():
    with pytest.raises(ValueError, match="dimension must be at least 1"):
        IVFVectorStore(0)
    with pytest.raises(ValueError, match="nlist must be at least 1"):
        IVFVectorStore(1, nlist=0)
    with pytest.raises(ValueError, match="nprobe must be between 1 and nlist"):
        IVFVectorStore(1, nlist=2, nprobe=3)
    with pytest.raises(ValueError, match="nprobe must be between 1 and nlist"):
        IVFVectorStore(1, nlist=2, nprobe=0)
    store = IVFVectorStore(dimension=2, nlist=2)
    store.add("a", [0.0, 0.0])
    with pytest.raises(ValueError, match="Vector must have 2 dimensions, got 1"):
        store.add("b", [1.0])
    with pytest.raises(ValueError, match="Vector with id 'a' already exists"):
        store.add("a", [1.0, 1.0])
    with pytest.raises(ValueError, match="Query vector must have 2 dimensions"):
        store.search([1.0])
    with pytest.raises(ValueError, match="top_k must be at least 1"):
        store.search([1.0, 1.0], top_k=0)
    with pytest.raises(ValueError, match="top_k must be at least 1"):
        store.search_exact([1.0, 1.0], top_k=0)
    with pytest.raises(ValueError, match="nprobe must be between 1 and nlist"):
        store.search([1.0, 1.0], nprobe=3)
    with pytest.raises(ValueError, match="nprobe must be between 1 and nlist"):
        store.search([1.0, 1.0], nprobe=0)
