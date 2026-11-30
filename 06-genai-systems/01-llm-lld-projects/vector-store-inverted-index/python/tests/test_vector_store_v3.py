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


# Same module name v3 uses internally: one shared sys.modules instance.
v2 = _load("vector_store_v2_shared", "../v2-extended/vector_store_v2.py")
v3 = _load("vector_store_v3", "../v3-optimized/vector_store_v3.py")


def populate(store, n=60, dim=4):
    for i in range(n):
        vector = [float(i + 1), float((i * 7) % 13 + 1), 1.0, float(dim)]
        metadata = {
            "tenant": "t%d" % (i % 10),       # 6 vectors per tenant
            "kind": "even" if i % 2 == 0 else "odd",
            "seq": i,
        }
        store.add_vector("v%d" % i, vector, metadata)


QUERY = [1.0, 2.0, 1.0, 4.0]
TENANT_FILTER = {"tenant": "t3"}


class TestIndexedVectorStore(unittest.TestCase):
    def test_filtered_results_identical_to_v2(self):
        s2 = v2.InMemoryVectorStore(dimension=4)
        populate(s2)
        s3 = v3.IndexedVectorStore(dimension=4)
        populate(s3)
        r2 = s2.query_similarity(QUERY, top_k=4, filter_meta=TENANT_FILTER)
        r3 = s3.query_similarity(QUERY, top_k=4, filter_meta=TENANT_FILTER)
        self.assertEqual([(e.id, sim) for e, sim in r2],
                         [(e.id, sim) for e, sim in r3])
        self.assertEqual(4, len(r3))
        self.assertTrue(all(e.metadata["tenant"] == "t3" for e, _ in r3))

    def test_index_path_counts_only_matching_candidates(self):
        store = v3.IndexedVectorStore(dimension=4)
        populate(store)
        store.reset_operation_counts()  # exclude graph-building during load
        store.query_similarity(QUERY, top_k=4, filter_meta=TENANT_FILTER)
        counts = store.operation_counts()
        # The measurable difference: 6 candidate similarity computations
        # (tenant t3 owns 6 of 60 vectors) and zero metadata-dict scans.
        self.assertEqual(6, counts["similarity_computations"])
        self.assertEqual(0, counts["metadata_evaluations"])
        self.assertEqual(1, counts["index_lookups"])

    def test_unfiltered_query_matches_v2_and_counts_scan(self):
        s2 = v2.InMemoryVectorStore(dimension=4)
        populate(s2)
        s3 = v3.IndexedVectorStore(dimension=4)
        populate(s3)
        s3.reset_operation_counts()
        r2 = [(e.id, sim) for e, sim in s2.query_similarity(QUERY, top_k=5)]
        r3 = [(e.id, sim) for e, sim in s3.query_similarity(QUERY, top_k=5)]
        self.assertEqual(r2, r3)
        self.assertEqual(60, s3.operation_counts()["similarity_computations"])

    def test_multi_term_filter_intersects_postings(self):
        store = v3.IndexedVectorStore(dimension=4)
        populate(store)
        store.reset_operation_counts()
        # tenant t3 owns ids 3,13,23,33,43,53 (all odd); kind filters to odd.
        results = store.query_similarity(
            QUERY, top_k=10, filter_meta={"tenant": "t3", "kind": "odd"})
        ids = sorted(e.id for e, _ in results)
        self.assertEqual(["v13", "v23", "v3", "v33", "v43", "v53"], ids)
        self.assertEqual(2, store.operation_counts()["index_lookups"])
        self.assertEqual(6, store.operation_counts()["similarity_computations"])

    def test_filter_matching_nothing_short_circuits(self):
        store = v3.IndexedVectorStore(dimension=4)
        populate(store)
        store.reset_operation_counts()
        self.assertEqual([], store.query_similarity(
            QUERY, filter_meta={"tenant": "nope"}))
        self.assertEqual(0, store.operation_counts()["similarity_computations"])

    def test_unhashable_filter_value_falls_back_to_v2_scan(self):
        s2 = v2.InMemoryVectorStore(dimension=4)
        populate(s2)
        store = v3.IndexedVectorStore(dimension=4)
        populate(store)
        # Lists are unhashable: v3 must scan like v2, with equal results.
        store.add_vector("vx", [9.0, 9.0, 9.0, 9.0], {"tags": ["a", "b"]})
        s2.add_vector("vx", [9.0, 9.0, 9.0, 9.0], {"tags": ["a", "b"]})
        filt = {"tags": ["a", "b"]}
        r2 = [(e.id, sim) for e, sim in s2.query_similarity(QUERY, filter_meta=filt)]
        r3 = [(e.id, sim) for e, sim in store.query_similarity(QUERY, filter_meta=filt)]
        self.assertEqual(r2, r3)
        self.assertEqual([("vx", r3[0][1])], r3)
        self.assertGreater(store.operation_counts()["metadata_evaluations"], 0)

    def test_replace_and_delete_keep_index_in_sync(self):
        store = v3.IndexedVectorStore(dimension=4)
        store.add_vector("a", [1.0, 0.0, 0.0, 1.0], {"tenant": "x"})
        store.add_vector("a", [1.0, 0.0, 0.0, 1.0], {"tenant": "y"})  # replace
        self.assertEqual([], store.query_similarity(QUERY, filter_meta={"tenant": "x"}))
        self.assertEqual(["a"], [e.id for e, _ in
                                 store.query_similarity(QUERY, filter_meta={"tenant": "y"})])
        store.delete_vector("a")
        self.assertEqual([], store.query_similarity(QUERY, filter_meta={"tenant": "y"}))
        self.assertEqual(0, store.operation_counts()["indexed_keys"])

    def test_graph_behavior_inherited_from_v2(self):
        # Add order and approximate_search traversal come from v2 unchanged.
        s2 = v2.InMemoryVectorStore(dimension=4)
        populate(s2, n=20)
        s3 = v3.IndexedVectorStore(dimension=4)
        populate(s3, n=20)
        a2 = [(e.id, sim) for e, sim in s2.approximate_search(QUERY, top_k=3)]
        a3 = [(e.id, sim) for e, sim in s3.approximate_search(QUERY, top_k=3)]
        self.assertEqual(a2, a3)
        self.assertEqual(s2.graph, s3.graph)
        self.assertEqual(s2.entry_point, s3.entry_point)

    def test_shared_v2_identity(self):
        self.assertIs(v3.VectorEntry, v2.VectorEntry)
        self.assertIs(v3.cosine_similarity, v2.cosine_similarity)
        self.assertTrue(issubclass(v3.IndexedVectorStore, v2.InMemoryVectorStore))

    def test_validation_inherited(self):
        with self.assertRaises(ValueError):
            v3.IndexedVectorStore(dimension=0)
        store = v3.IndexedVectorStore(dimension=4)
        with self.assertRaises(ValueError):
            store.query_similarity([1.0, 2.0])


if __name__ == '__main__':
    unittest.main()
