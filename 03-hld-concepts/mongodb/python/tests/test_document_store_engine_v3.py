"""Tests for the v3 document store: everything v2 pins, plus $in served from the index.
The module is loaded under its own name so these tests never exercise another version."""
import importlib.util
import os
import sys
import unittest

_PATH = os.path.join(os.path.dirname(__file__), "..", "v3-optimized", "document_store_engine.py")
_spec = importlib.util.spec_from_file_location("document_store_engine_v3", _PATH)
_module = importlib.util.module_from_spec(_spec)
sys.modules[_spec.name] = _module
_spec.loader.exec_module(_module)
Engine = _module.DocumentStoreEngine


class SpyLock:
    def __init__(self):
        self.entered = 0
        self.exited = 0

    def __enter__(self):
        self.entered += 1

    def __exit__(self, *exc):
        self.exited += 1
        return False


def ids(docs):
    return sorted(d["_id"] for d in docs)


class TestEngine(unittest.TestCase):
    def setUp(self):
        self.engine = Engine()
        self.users = [
            {"name": "Alice", "age": 25, "address": {"city": "NYC", "zip": "1"}, "tags": ["a", "b"]},
            {"name": "Bob", "age": 30, "address": {"city": "SF", "zip": "2"}, "tags": []},
            {"name": "Cara", "age": 35, "address": {"city": "NYC", "zip": "3"}},
        ]
        for u in self.users:
            self.engine.insert("u", u)

    def coll(self):
        return self.engine.get_collection("u")

    # --- insert ---
    def test_generated_ids_count_up_and_explicit_ids_are_stringified(self):
        e = Engine()
        self.assertEqual("1", e.insert("c", {"x": 1}))
        self.assertEqual("2", e.insert("c", {"x": 2}))
        self.assertEqual("7", e.insert("c", {"_id": 7, "x": 3}))
        self.assertEqual("3", e.insert("c", {"x": 4}))
        self.assertEqual({"_id": "7", "x": 3}, e.find("c", {"_id": "7"})[0])

    def test_inserting_the_same_id_replaces_the_document(self):
        self.engine.insert("u", {"_id": "1", "name": "New"})
        self.assertEqual([{"_id": "1", "name": "New"}], self.engine.find("u", {"_id": "1"}))
        self.assertEqual(3, len(self.engine.find("u")))

    def test_insert_stores_a_copy_and_leaves_the_input_without_an_id(self):
        doc = {"name": "Dan", "nested": {"k": [1]}}
        doc_id = self.engine.insert("u", doc)
        self.assertNotIn("_id", doc)
        doc["nested"]["k"].append(2)
        self.assertEqual({"k": [1]}, self.engine.find("u", {"_id": doc_id})[0]["nested"])

    def test_find_results_are_copies(self):
        found = self.engine.find("u", {"name": "Alice"})[0]
        found["address"]["city"] = "changed"
        found["name"] = "changed"
        again = self.engine.find("u", {"name": "Alice"})[0]
        self.assertEqual("NYC", again["address"]["city"])

    # --- find and operators ---
    def test_find_without_a_query_returns_everything(self):
        self.assertEqual(["1", "2", "3"], ids(self.engine.find("u")))
        self.assertEqual(["1", "2", "3"], ids(self.engine.find("u", {})))
        self.assertEqual(["1", "2", "3"], ids(self.engine.find("u", None)))

    def test_plain_equality_and_nested_paths(self):
        self.assertEqual(["2"], ids(self.engine.find("u", {"name": "Bob"})))
        self.assertEqual(["1", "3"], ids(self.engine.find("u", {"address.city": "NYC"})))
        self.assertEqual([], ids(self.engine.find("u", {"address.city": "LA"})))
        self.assertEqual([], ids(self.engine.find("u", {"name.first": "Bob"})))
        self.assertEqual(["1"], ids(self.engine.find("u", {"name": "Alice", "age": 25})))
        self.assertEqual([], ids(self.engine.find("u", {"name": "Alice", "age": 30})))

    def test_eq_operator(self):
        self.assertEqual(["2"], ids(self.engine.find("u", {"age": {"$eq": 30}})))
        self.assertEqual([], ids(self.engine.find("u", {"age": {"$eq": 31}})))

    def test_gt_operator_is_strict_and_skips_missing_and_incomparable_values(self):
        self.assertEqual(["2", "3"], ids(self.engine.find("u", {"age": {"$gt": 25}})))
        self.assertEqual([], ids(self.engine.find("u", {"age": {"$gt": 35}})))
        self.assertEqual([], ids(self.engine.find("u", {"missing": {"$gt": 0}})))
        self.assertEqual([], ids(self.engine.find("u", {"name": {"$gt": 5}})))
        self.assertEqual(["1", "2", "3"], ids(self.engine.find("u", {"name": {"$gt": "A"}})))

    def test_in_operator(self):
        self.assertEqual(["1", "3"], ids(self.engine.find("u", {"age": {"$in": [25, 35, 99]}})))
        self.assertEqual(["1"], ids(self.engine.find("u", {"age": {"$in": (25,)}})))
        self.assertEqual(["2"], ids(self.engine.find("u", {"age": {"$in": {30}}})))
        self.assertEqual([], ids(self.engine.find("u", {"age": {"$in": 25}})))
        self.assertEqual([], ids(self.engine.find("u", {"age": {"$in": []}})))

    def test_elem_match_operator(self):
        e = Engine()
        e.insert("c", {"items": [{"n": "a", "q": 1}, {"n": "b", "q": 5}]})
        e.insert("c", {"items": [{"n": "a", "q": 5}]})
        e.insert("c", {"items": ["a", 5]})
        e.insert("c", {"items": "text"})
        self.assertEqual(["1"], ids(e.find("c", {"items": {"$elemMatch": {"n": "b", "q": {"$gt": 1}}}})))
        self.assertEqual(["1", "2"], ids(e.find("c", {"items": {"$elemMatch": {"q": 5}}})))
        self.assertEqual([], ids(e.find("c", {"items": {"$elemMatch": {"n": "z"}}})))
        self.assertEqual([], ids(e.find("c", {"missing": {"$elemMatch": {"n": "a"}}})))

    def test_unknown_operators_and_combined_operators(self):
        self.assertEqual([], ids(self.engine.find("u", {"age": {"$lt": 99}})))
        self.assertEqual(["2"], ids(self.engine.find("u", {"age": {"$gt": 25, "$in": [30, 99]}})))
        self.assertEqual([], ids(self.engine.find("u", {"age": {"$gt": 25, "$lt": 99}})))
        self.assertEqual([], ids(self.engine.find("u", {"age": {"$gt": 99, "$in": [30]}})))
        self.assertEqual([], ids(self.engine.find("u", {"age": {"$eq": 30}, "name": "Alice"})))

    # --- projection ---
    def test_include_projection(self):
        found = self.engine.find("u", {"name": "Alice"}, {"name": 1, "address.city": 1})
        self.assertEqual([{"_id": "1", "name": "Alice", "address": {"city": "NYC"}}], found)

    def test_include_projection_can_drop_the_id_and_skips_missing_fields(self):
        found = self.engine.find("u", {"name": "Cara"}, {"name": 1, "tags": 1, "_id": 0})
        self.assertEqual([{"name": "Cara"}], found)
        found = self.engine.find("u", {"name": "Cara"}, {"name": 1, "_id": 1})
        self.assertEqual([{"_id": "3", "name": "Cara"}], found)

    def test_include_projection_keeps_zero_and_empty_values(self):
        e = Engine()
        e.insert("c", {"n": 0, "l": [], "s": ""})
        self.assertEqual([{"_id": "1", "n": 0, "l": [], "s": ""}], e.find("c", None, {"n": 1, "l": 1, "s": 1}))

    def test_exclude_projection(self):
        found = self.engine.find("u", {"name": "Alice"}, {"age": 0, "address.zip": 0, "tags": 0})
        self.assertEqual([{"_id": "1", "name": "Alice", "address": {"city": "NYC"}}], found)
        found = self.engine.find("u", {"name": "Alice"}, {"_id": 0})
        self.assertNotIn("_id", found[0])
        self.assertEqual(4, len(found[0]))

    def test_exclude_projection_ignores_paths_that_do_not_exist(self):
        found = self.engine.find("u", {"name": "Alice"}, {"nope": 0, "name.x": 0, "nope.deeper": 0, "nope.age": 0, "name.age": 0})
        self.assertEqual(self.engine.find("u", {"name": "Alice"}), found)
        self.assertEqual("Alice", found[0]["name"])

    def test_empty_projection_returns_the_whole_document(self):
        self.assertEqual(self.engine.find("u", {"name": "Bob"}), self.engine.find("u", {"name": "Bob"}, {}))
        self.assertEqual(5, len(self.engine.find("u", {"name": "Alice"}, {})[0]))

    def test_projected_documents_are_copies(self):
        found = self.engine.find("u", {"name": "Alice"}, {"address": 1, "tags": 1})[0]
        found["address"]["city"] = "changed"
        found["tags"].append("z")
        again = self.engine.find("u", {"name": "Alice"})[0]
        self.assertEqual(("NYC", ["a", "b"]), (again["address"]["city"], again["tags"]))
        found = self.engine.find("u", {"name": "Alice"}, {"age": 0})[0]
        found["tags"].append("z")
        self.assertEqual(["a", "b"], self.engine.find("u", {"name": "Alice"})[0]["tags"])

    # --- indexes ---
    def test_create_index_covers_existing_documents_and_skips_unhashable_values(self):
        self.engine.create_index("u", "age")
        self.engine.create_index("u", "address.city")
        self.engine.create_index("u", "tags")
        self.engine.create_index("u", "address")
        self.assertEqual({25: {"1"}, 30: {"2"}, 35: {"3"}}, self.coll().indexes["age"])
        self.assertEqual({"NYC": {"1", "3"}, "SF": {"2"}}, self.coll().indexes["address.city"])
        self.assertEqual({}, self.coll().indexes["tags"])
        self.assertEqual({}, self.coll().indexes["address"])

    def test_creating_an_index_twice_keeps_the_first_one(self):
        self.engine.create_index("u", "age")
        first = self.coll().indexes["age"]
        self.engine.create_index("u", "age")
        self.assertIs(first, self.coll().indexes["age"])

    def test_insert_updates_existing_indexes(self):
        self.engine.create_index("u", "age")
        self.engine.create_index("u", "address.city")
        self.engine.insert("u", {"name": "Dan", "age": 30, "address": {"city": "SF"}})
        self.engine.insert("u", {"name": "Eve", "age": None, "address": {"city": ["x"]}})
        self.engine.insert("u", {"name": "Fay"})
        self.engine.insert("u", {"name": "Gus", "age": 40, "address": {"city": "LA"}})
        self.assertEqual({25: {"1"}, 30: {"2", "4"}, 35: {"3"}, 40: {"7"}}, self.coll().indexes["age"])
        self.assertEqual({"NYC": {"1", "3"}, "SF": {"2", "4"}, "LA": {"7"}}, self.coll().indexes["address.city"])

    def test_indexed_queries_give_the_same_answers_as_scans(self):
        queries = [{"age": 30}, {"age": {"$eq": 30}}, {"address.city": "NYC"}, {"age": 30, "address.city": "NYC"},
                   {"age": 25, "address.city": "NYC"}, {"age": 99}, {"age": {"$gt": 25}}, {"name": "Bob"},
                   {"age": {"$in": [25, 30]}}, {"tags": []}]
        plain = Engine()
        for u in self.users:
            plain.insert("u", dict(u))
        self.engine.create_index("u", "age")
        self.engine.create_index("u", "address.city")
        for q in queries:
            self.assertEqual(ids(plain.find("u", q)), ids(self.engine.find("u", q)), q)

    def test_the_index_narrows_the_candidates_for_equality(self):
        self.engine.create_index("u", "age")
        self.engine.create_index("u", "address.city")
        # a stale index entry shows the index is what supplies the candidates
        self.coll().indexes["age"][30] = {"1"}
        self.assertEqual([], ids(self.engine.find("u", {"age": 30})))
        self.assertEqual(["1"], ids(self.engine.find("u", {"age": {"$eq": 25}})))
        self.coll().indexes["age"][25] = {"1", "ghost"}
        self.assertEqual(["1"], ids(self.engine.find("u", {"age": 25})))
        self.coll().indexes["age"][25] = {"1", "2"}
        self.coll().indexes["address.city"]["NYC"] = {"2", "3"}
        self.assertEqual([], ids(self.engine.find("u", {"age": 25, "address.city": "NYC"})))
        self.assertEqual(["3"], ids(self.engine.find("u", {"age": {"$gt": 0}, "address.city": "NYC", "name": "Cara"})))

    def test_the_index_narrows_the_candidates_for_the_eq_operator(self):
        self.engine.create_index("u", "age")
        self.engine.create_index("u", "address.city")
        self.coll().indexes["age"][30] = {"1"}
        self.assertEqual([], ids(self.engine.find("u", {"age": {"$eq": 30}})))
        self.coll().indexes["age"][30] = {"2", "3"}
        self.coll().indexes["address.city"]["NYC"] = {"1", "3"}
        self.assertEqual([], ids(self.engine.find("u", {"age": {"$eq": 30}, "address.city": {"$eq": "NYC"}})))
        self.coll().indexes["age"][35] = {"1", "3"}
        self.assertEqual(["3"], ids(self.engine.find("u", {"age": {"$eq": 35}, "address.city": {"$eq": "NYC"}})))
        self.assertEqual([], ids(self.engine.find("u", {"age": {"$eq": 99}})))
        # the second index must cut the candidates of the first (a stale entry makes the cut visible)
        self.coll().indexes["age"][30] = {"2"}
        self.coll().indexes["address.city"]["SF"] = {"1"}
        self.assertEqual([], ids(self.engine.find("u", {"age": {"$eq": 30}, "address.city": {"$eq": "SF"}})))

    def test_matching_returns_real_booleans(self):
        m = self.coll()._matches
        doc = {"a": 5, "l": [{"x": 1}], "s": "t"}
        for query, expected in (({}, True), (None, True), ({"a": 5}, True), ({"a": 6}, False), ({"a": {"$eq": 5}}, True),
                                ({"a": {"$eq": 6}}, False), ({"a": {"$gt": 4}}, True), ({"a": {"$gt": 5}}, False),
                                ({"zz": {"$gt": 1}}, False), ({"s": {"$gt": 1}}, False), ({"a": {"$in": [5]}}, True),
                                ({"a": {"$in": [6]}}, False), ({"a": {"$in": 5}}, False), ({"l": {"$elemMatch": {"x": 1}}}, True),
                                ({"l": {"$elemMatch": {"x": 2}}}, False), ({"a": {"$elemMatch": {"x": 1}}}, False),
                                ({"a": {"$nope": 1}}, False)):
            self.assertIs(expected, m(doc, query), query)

    def test_list_and_dict_conditions_are_not_looked_up_in_the_index(self):
        self.engine.create_index("u", "tags")
        self.assertEqual(["1"], ids(self.engine.find("u", {"tags": ["a", "b"]})))

    # --- collections and locks ---
    def test_collections_are_created_once_and_kept_apart(self):
        self.assertIs(self.engine.get_collection("u"), self.engine.get_collection("u"))
        self.assertIsNot(self.engine.get_collection("u"), self.engine.get_collection("other"))
        self.assertEqual([], self.engine.find("other"))
        self.assertEqual(["u", "other"], list(self.engine.collections))

    def test_every_collection_call_holds_its_lock_once(self):
        spy = SpyLock()
        coll = self.coll()
        coll.lock = spy
        coll.insert({"name": "Z"})
        self.assertEqual((1, 1), (spy.entered, spy.exited))
        coll.create_index("age")
        self.assertEqual((2, 2), (spy.entered, spy.exited))
        coll.find({"name": "Z"})
        self.assertEqual((3, 3), (spy.entered, spy.exited))

    def test_the_engine_lock_guards_collection_lookup(self):
        spy = SpyLock()
        self.engine.engine_lock = spy
        self.engine.get_collection("u")
        self.assertEqual((1, 1), (spy.entered, spy.exited))
        self.engine.insert("u", {"x": 1})
        self.assertEqual((2, 2), (spy.entered, spy.exited))
        self.engine.find("u")
        self.assertEqual((3, 3), (spy.entered, spy.exited))
        self.engine.create_index("u", "x")
        self.assertEqual((4, 4), (spy.entered, spy.exited))

    def test_default_state_of_a_new_collection(self):
        c = Engine().get_collection("fresh")
        self.assertEqual(({}, {}, 1), (c.documents, c.indexes, c.id_generator))

    # --- v2: delete ---
    def test_delete_removes_matching_documents_and_returns_the_count(self):
        self.assertEqual(2, self.engine.delete("u", {"address.city": "NYC"}))
        self.assertEqual(["2"], ids(self.engine.find("u")))
        self.assertEqual(0, self.engine.delete("u", {"address.city": "NYC"}))
        self.assertEqual(1, self.engine.delete("u", {"age": {"$gt": 0}}))
        self.assertEqual([], self.engine.find("u"))

    def test_delete_without_a_match_changes_nothing(self):
        self.assertEqual(0, self.engine.delete("u", {"name": "Nobody"}))
        self.assertEqual(3, len(self.engine.find("u")))

    def test_delete_with_an_empty_or_missing_query_removes_everything(self):
        self.assertEqual(3, self.engine.delete("u", {}))
        self.assertEqual([], self.engine.find("u"))
        self.engine.insert("u", {"x": 1})
        self.assertEqual(1, self.engine.delete("u"))
        self.assertEqual(0, self.engine.delete("u"))

    def test_delete_uses_the_same_matching_as_find(self):
        self.assertEqual(0, self.engine.delete("u", {"age": {"$lt": 99}}))
        self.assertEqual(1, self.engine.delete("u", {"age": {"$gt": 25, "$in": [30, 99]}}))
        self.assertEqual(["1", "3"], ids(self.engine.find("u")))

    def test_delete_keeps_indexes_in_step(self):
        self.engine.create_index("u", "age")
        self.engine.create_index("u", "address.city")
        self.engine.create_index("u", "tags")
        self.engine.delete("u", {"name": "Alice"})
        self.assertEqual({30: {"2"}, 35: {"3"}}, self.coll().indexes["age"])
        self.assertEqual({"NYC": {"3"}, "SF": {"2"}}, self.coll().indexes["address.city"])
        self.assertEqual({}, self.coll().indexes["tags"])
        self.engine.delete("u", {"address.city": "NYC"})
        self.assertEqual({30: {"2"}}, self.coll().indexes["age"])
        self.assertEqual({"SF": {"2"}}, self.coll().indexes["address.city"])
        self.assertEqual([], self.engine.find("u", {"age": 25}))

    def test_deleting_one_of_two_documents_with_the_same_indexed_value_keeps_the_other(self):
        self.engine.create_index("u", "address.city")
        self.engine.delete("u", {"name": "Cara"})
        self.assertEqual({"NYC": {"1"}, "SF": {"2"}}, self.coll().indexes["address.city"])
        self.assertEqual(["1"], ids(self.engine.find("u", {"address.city": "NYC"})))

    def test_delete_ignores_indexed_fields_the_document_lacks(self):
        self.engine.create_index("u", "age")
        self.engine.insert("u", {"name": "NoAge"})
        self.engine.insert("u", {"name": "NullAge", "age": None})
        self.assertEqual(2, self.engine.delete("u", {"name": {"$in": ["NoAge", "NullAge"]}}))
        self.assertEqual({25: {"1"}, 30: {"2"}, 35: {"3"}}, self.coll().indexes["age"])

    def test_delete_drops_falsy_indexed_values_from_the_index(self):
        # 0, False and "" are falsy but still indexed, whether the index is built before or after the insert;
        # deleting the only document with such a value must drop the key.
        self.engine.insert("u", {"m": 0})
        self.engine.create_index("u", "m")
        self.assertEqual({0: {"4"}}, self.coll().indexes["m"])
        self.engine.create_index("u", "n")
        self.engine.create_index("u", "b")
        self.engine.create_index("u", "s")
        self.engine.insert("u", {"n": 0, "b": False, "s": ""})
        self.assertEqual({0: {"5"}}, self.coll().indexes["n"])
        self.assertEqual({False: {"5"}}, self.coll().indexes["b"])
        self.assertEqual({"": {"5"}}, self.coll().indexes["s"])
        self.assertEqual(1, self.engine.delete("u", {"n": 0}))
        self.assertEqual({}, self.coll().indexes["n"])
        self.assertEqual({}, self.coll().indexes["b"])
        self.assertEqual({}, self.coll().indexes["s"])
        self.assertEqual(1, self.engine.delete("u", {"m": 0}))
        self.assertEqual({}, self.coll().indexes["m"])

    def test_deleted_ids_are_not_reused_and_the_collection_is_created_on_demand(self):
        self.engine.delete("u", {})
        self.assertEqual("4", self.engine.insert("u", {"x": 1}))
        self.assertEqual(0, self.engine.delete("brand-new", {"x": 1}))
        self.assertIn("brand-new", self.engine.collections)

    def test_delete_holds_the_collection_lock_once(self):
        spy = SpyLock()
        coll = self.coll()
        coll.lock = spy
        coll.delete({"name": "Alice"})
        self.assertEqual((1, 1), (spy.entered, spy.exited))
        self.assertEqual(0, coll.delete({"name": "Alice"}))
        self.assertEqual((2, 2), (spy.entered, spy.exited))

    # --- v3: $in served from the index ---
    def test_in_query_uses_the_index_and_scans_only_the_candidates(self):
        self.engine.create_index("u", "age")
        self.engine.find("u", {"name": "Alice"})  # no index on name: scans everything
        self.assertEqual(3, self.coll().last_scanned)
        self.assertEqual(["1", "3"], ids(self.engine.find("u", {"age": {"$in": [25, 35]}})))
        self.assertEqual(2, self.coll().last_scanned)

    def test_in_query_without_an_index_scans_everything(self):
        self.assertEqual(["1", "3"], ids(self.engine.find("u", {"age": {"$in": [25, 35]}})))
        self.assertEqual(3, self.coll().last_scanned)

    def test_in_index_answers_match_a_scan(self):
        expected = ids(self.engine.find("u", {"age": {"$in": [25, 35, 99]}}))
        self.engine.create_index("u", "age")
        self.assertEqual(expected, ids(self.engine.find("u", {"age": {"$in": [25, 35, 99]}})))
        self.assertEqual(2, self.coll().last_scanned)

    def test_in_accepts_tuples_and_sets(self):
        self.engine.create_index("u", "age")
        self.assertEqual(["1", "3"], ids(self.engine.find("u", {"age": {"$in": (25, 35)}})))
        self.assertEqual(2, self.coll().last_scanned)
        self.assertEqual(["2"], ids(self.engine.find("u", {"age": {"$in": {30}}})))
        self.assertEqual(1, self.coll().last_scanned)

    def test_in_with_an_empty_list_matches_nothing_and_scans_nothing(self):
        self.engine.create_index("u", "age")
        self.assertEqual([], self.engine.find("u", {"age": {"$in": []}}))
        self.assertEqual(0, self.coll().last_scanned)

    def test_in_with_a_none_item_skips_the_index(self):
        # None is never an index key, but a missing field matches $in [..., None] in a scan.
        self.engine.create_index("u", "age")
        self.engine.insert("u", {"name": "NoAge"})
        self.assertEqual(["1", "4"], ids(self.engine.find("u", {"age": {"$in": [25, None]}})))
        self.assertEqual(4, self.coll().last_scanned)

    def test_in_with_an_unhashable_item_skips_the_index(self):
        # dict/list values are never index keys; looking one up must fall back to a scan.
        self.engine.create_index("u", "tags")
        self.assertEqual(["1"], ids(self.engine.find("u", {"tags": {"$in": [["a", "b"]]}})))
        self.assertEqual(3, self.coll().last_scanned)

    def test_in_with_an_unhashable_item_falls_back_but_keeps_other_indexed_conditions(self):
        # An unhashable $in item skips only that field's index; other indexed conditions still narrow the scan, and nothing raises.
        self.engine.create_index("u", "a")
        self.engine.create_index("u", "b")
        self.engine.insert("u", {"a": 1, "b": [1]})
        self.engine.insert("u", {"a": 1, "b": 2})
        self.engine.insert("u", {"a": 2, "b": 2})
        self.assertEqual(["4", "5"], ids(self.engine.find("u", {"a": 1, "b": {"$in": [[1], 2]}})))
        self.assertEqual(2, self.coll().last_scanned)

    def test_in_serves_falsy_values_from_the_index(self):
        # 0, "" and False are falsy but valid index keys; $in over them is still index-served.
        self.engine.create_index("u", "n")
        self.engine.insert("u", {"n": 0})
        self.engine.insert("u", {"n": ""})
        self.engine.insert("u", {"n": 1})
        self.assertEqual(["4", "5"], ids(self.engine.find("u", {"n": {"$in": [0, ""]}})))
        self.assertEqual(2, self.coll().last_scanned)
        self.assertEqual(["4"], ids(self.engine.find("u", {"n": {"$in": [False]}})))
        self.assertEqual(1, self.coll().last_scanned)

    def test_in_with_a_non_collection_value_matches_nothing(self):
        self.engine.create_index("u", "age")
        self.assertEqual([], self.engine.find("u", {"age": {"$in": 25}}))
        self.assertEqual(3, self.coll().last_scanned)

    def test_in_intersects_with_another_indexed_field(self):
        self.engine.create_index("u", "age")
        self.engine.create_index("u", "address.city")
        self.assertEqual(["1"], ids(self.engine.find("u", {"age": {"$in": [25, 30]}, "address.city": "NYC"})))
        self.assertEqual(["1"], ids(self.engine.find("u", {"address.city": "NYC", "age": {"$in": [25, 30]}})))
        self.assertEqual(1, self.coll().last_scanned)

    def test_stale_index_entries_are_examined_but_not_returned(self):
        # Insert-overwrite leaves the old value's index entry behind (inherited quirk); a stale candidate is scanned, then filtered by matching.
        self.engine.create_index("u", "f")
        self.engine.insert("u", {"_id": "x", "f": "a"})
        self.engine.insert("u", {"_id": "x", "f": "b"})
        self.assertEqual({"a": {"x"}, "b": {"x"}}, self.coll().indexes["f"])
        self.assertEqual([], self.engine.find("u", {"f": {"$in": ["a"]}}))
        self.assertEqual(1, self.coll().last_scanned)
        self.assertEqual(["x"], ids(self.engine.find("u", {"f": {"$in": ["b"]}})))
        self.assertEqual(1, self.coll().last_scanned)

    def test_last_scanned_starts_at_zero(self):
        self.assertEqual(0, self.coll().last_scanned)

    def test_last_scanned_counts_candidates_not_matches(self):
        self.engine.create_index("u", "age")
        self.assertEqual([], self.engine.find("u", {"age": {"$in": [99]}}))
        self.assertEqual(0, self.coll().last_scanned)
        self.assertEqual([], self.engine.find("u", {"age": {"$in": [25]}, "name": "Nobody"}))
        self.assertEqual(1, self.coll().last_scanned)  # candidate examined, filtered out by name


if __name__ == "__main__":
    unittest.main()
