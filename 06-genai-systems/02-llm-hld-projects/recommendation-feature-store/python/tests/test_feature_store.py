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


fs = _load("feature_store_v1", "../v1-basic/feature_store.py")


CATALOG = [fs.Item(id="item-%02d" % i, text="item %d" % i) for i in range(30)]


def make_service(store, candidate_count=20, shortlist_size=10):
    service = fs.RecommendationService(
        store=store,
        retriever=fs.FakeCandidateRetriever(CATALOG),
        ranker=fs.FakeRankerModel(),
        reranker=fs.FakeLlmReranker(),
        candidate_count=candidate_count, shortlist_size=shortlist_size)
    service.track_feature("user_events_1h")
    return service


class TestFeatureStoreV1(unittest.TestCase):
    def test_main_path_streaming_updates_online_store(self):
        store = fs.FeatureStore()
        counter = fs.RollingWindowCounter(window_seconds=3600)
        stream = fs.StreamProcessor(store, counter)
        stream.process(fs.Event(user_id="u1", item_id="i1", kind="view", ts=100.0))
        stream.process(fs.Event(user_id="u1", item_id="i2", kind="click", ts=200.0))
        online = store.get_online("u1", "user_events_1h")
        self.assertIsNotNone(online)
        self.assertEqual(2.0, online.value)
        self.assertEqual(fs.STREAMING, online.category)
        # A stale (older) write must not overwrite a newer online value.
        store.materialize_online(fs.FeatureValue(
            entity_id="u1", feature="user_events_1h", value=99.0,
            ts=50.0, category=fs.BATCH))
        self.assertEqual(2.0, store.get_online("u1", "user_events_1h").value)

    def test_main_path_recommendation_flow(self):
        store = fs.FeatureStore()
        stream = fs.StreamProcessor(store, fs.RollingWindowCounter(3600))
        for i in range(3):
            stream.process(fs.Event(user_id="u1", item_id="i%d" % i,
                                    kind="view", ts=100.0 + i))
        service = make_service(store)
        results = service.recommend("u1")
        self.assertEqual(10, len(results))
        self.assertEqual([item.id for item in results],
                         sorted(item.id for item in results))  # fake reranker
        self.assertTrue(all(item in CATALOG for item in results))

    def test_no_skew_stream_and_batch_compute_identically(self):
        # The SAME counter feeds both paths (DESIGN 2.1 skew guard).
        counter = fs.RollingWindowCounter(window_seconds=3600)
        store = fs.FeatureStore()
        stream = fs.StreamProcessor(store, counter)
        events = [fs.Event(user_id="u1", item_id="i%d" % i, kind="view",
                           ts=100.0 * (i + 1)) for i in range(5)]
        for event in events:
            stream.process(event)
        batch_store = fs.FeatureStore()
        batch = fs.BatchProcessor(batch_store, counter)
        batch.backfill(events, timestamps=[500.0])
        self.assertEqual(stream._counter.compute(events, 500.0),
                         batch_store.get_online("u1", "user_events_1h").value)
        self.assertEqual(store.get_online("u1", "user_events_1h").value,
                         batch_store.get_online("u1", "user_events_1h").value)

    def test_point_in_time_join_never_sees_the_future(self):
        store = fs.FeatureStore()
        store.log_offline(fs.FeatureValue(entity_id="u1", feature="f",
                                          value=1.0, ts=100.0, category=fs.BATCH))
        store.log_offline(fs.FeatureValue(entity_id="u1", feature="f",
                                          value=2.0, ts=200.0, category=fs.BATCH))
        # AS OF 150 sees only the T=100 value; T=200 is the future.
        self.assertEqual(1.0, store.point_in_time_join("u1", "f", 150.0).value)
        self.assertEqual(2.0, store.point_in_time_join("u1", "f", 200.0).value)
        # Boundary: exactly at the timestamp is visible (T <= as_of).
        self.assertEqual(1.0, store.point_in_time_join("u1", "f", 100.0).value)

    def test_failure_path_no_leakage_before_first_log(self):
        store = fs.FeatureStore()
        store.log_offline(fs.FeatureValue(entity_id="u1", feature="f",
                                          value=5.0, ts=1000.0, category=fs.BATCH))
        # A training row at T=10 predates all data: the feature must be
        # None, not the future 5.0 (data leakage).
        self.assertIsNone(store.point_in_time_join("u1", "f", 10.0))
        row = store.training_row("u1", ["f", "missing"], as_of=10.0)
        self.assertEqual({"f": None, "missing": None}, row)
        row_later = store.training_row("u1", ["f"], as_of=1000.0)
        self.assertEqual({"f": 5.0}, row_later)

    def test_training_row_uses_pit_values_at_label_time(self):
        store = fs.FeatureStore()
        for ts, value in ((100.0, 1.0), (300.0, 3.0)):
            store.log_offline(fs.FeatureValue(entity_id="u1", feature="f",
                                              value=value, ts=ts, category=fs.BATCH))
        # Label at T=250 must join the T=100 feature value.
        row = store.training_row("u1", ["f"], as_of=250.0)
        self.assertEqual({"f": 1.0}, row)

    def test_validation(self):
        with self.assertRaises(ValueError):
            fs.RollingWindowCounter(window_seconds=0)
        with self.assertRaises(ValueError):
            fs.FakeCandidateRetriever([])
        store = fs.FeatureStore()
        service = make_service(store)
        with self.assertRaises(ValueError):
            service.recommend("")
        with self.assertRaises(ValueError):
            fs.RecommendationService(
                store=store, retriever=fs.FakeCandidateRetriever(CATALOG),
                ranker=fs.FakeRankerModel(), reranker=fs.FakeLlmReranker(),
                candidate_count=5, shortlist_size=10)


if __name__ == '__main__':
    unittest.main()
