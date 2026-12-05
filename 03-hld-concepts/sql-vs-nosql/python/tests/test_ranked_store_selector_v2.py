import importlib.util
import os

import pytest

_HERE = os.path.dirname(os.path.abspath(__file__))
_PATH = os.path.join(_HERE, "..", "v2-extended", "ranked_store_selector.py")
_SPEC = importlib.util.spec_from_file_location("ranked_store_selector_v2", _PATH)
v2 = importlib.util.module_from_spec(_SPEC)
_SPEC.loader.exec_module(v2)
Workload, rank_stores, choose_store, STORES = v2.Workload, v2.rank_stores, v2.choose_store, v2.STORES

# Expected points per need, in STORES order: Relational, Document, KeyValue, WideColumn, Graph.
TABLE = {
    "strong_transactions": [3, 1, 0, -1, 1],
    "join_heavy_queries": [3, 0, -2, -2, 1],
    "flexible_schema": [-1, 3, 1, 0, 0],
    "massive_scale": [-2, 2, 3, 3, -1],
    "graph_traversals": [0, 0, -1, -1, 3],
    "key_lookups_only": [0, 1, 3, 0, 0],
    "time_series_writes": [-1, 0, 0, 3, -1],
}


def _scores(workload):
    return {r.store: r.score for r in rank_stores(workload)}


@pytest.mark.parametrize("need", sorted(TABLE))
def test_each_need_scores_every_store_exactly(need):
    scores = _scores(Workload(**{need: True}))
    assert [scores[s] for s in STORES] == TABLE[need]


def test_stores_order_and_no_needs_default_to_relational():
    assert STORES == ("Relational", "Document", "KeyValue", "WideColumn", "Graph")
    ranked = rank_stores(Workload())
    assert [r.store for r in ranked] == list(STORES)
    assert [r.score for r in ranked] == [0, 0, 0, 0, 0]
    assert all(r.reasons == () for r in ranked)
    assert choose_store(Workload()) == "Relational"


def test_scores_add_up_across_needs_and_rank_best_first():
    ranked = rank_stores(Workload(massive_scale=True, key_lookups_only=True))
    assert [(r.store, r.score) for r in ranked] == [
        ("KeyValue", 6), ("Document", 3), ("WideColumn", 3), ("Graph", -1), ("Relational", -2)]


def test_ties_keep_store_order():
    # Document and WideColumn both score 3 above; Document comes first in STORES.
    ranked = rank_stores(Workload(massive_scale=True, key_lookups_only=True))
    assert [r.store for r in ranked[1:3]] == ["Document", "WideColumn"]
    tie = rank_stores(Workload(strong_transactions=True, graph_traversals=True))
    assert [(r.store, r.score) for r in tie] == [
        ("Graph", 4), ("Relational", 3), ("Document", 1), ("KeyValue", -1), ("WideColumn", -2)]


def test_reasons_list_each_active_need_in_table_order_with_sign():
    r = [x for x in rank_stores(Workload(strong_transactions=True, massive_scale=True)) if x.store == "Relational"][0]
    assert r.reasons == ("strong_transactions: +3", "massive_scale: -2")
    assert r.score == 1
    g = [x for x in rank_stores(Workload(graph_traversals=True)) if x.store == "Graph"][0]
    assert g.reasons == ("graph_traversals: +3",)
    z = [x for x in rank_stores(Workload(join_heavy_queries=True)) if x.store == "KeyValue"][0]
    assert z.reasons == ("join_heavy_queries: -2",)


def test_choose_store_matches_the_v1_questions():
    assert choose_store(Workload(strong_transactions=True)) == "Relational"
    assert choose_store(Workload(join_heavy_queries=True)) == "Relational"
    assert choose_store(Workload(flexible_schema=True)) == "Document"
    assert choose_store(Workload(massive_scale=True)) == "KeyValue"
    assert choose_store(Workload(graph_traversals=True)) == "Graph"
    assert choose_store(Workload(time_series_writes=True, massive_scale=True)) == "WideColumn"


def test_none_workload_rejected_and_workload_is_frozen():
    with pytest.raises(ValueError, match="workload must not be None"):
        rank_stores(None)
    with pytest.raises(Exception):
        Workload().massive_scale = True


def test_zero_points_are_shown_with_a_plus_sign():
    r = [x for x in rank_stores(Workload(key_lookups_only=True)) if x.store == "Relational"][0]
    assert r.reasons == ("key_lookups_only: +0",)
    assert r.score == 0
