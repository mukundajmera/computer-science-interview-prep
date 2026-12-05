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


fs = _load("feature_store_v2_fresh", "../v2-extended/feature_store.py")

CATALOG = [fs.Item(id="item-%02d" % i, text="item %d" % i) for i in range(30)]


def value(ts, category=fs.STREAMING, v=3.0, entity="u1", feature="f"):
    return fs.FeatureValue(entity_id=entity, feature=feature, value=v, ts=ts, category=category)


def make_service(store, candidate_count=20, shortlist_size=10):
    service = fs.RecommendationService(
        store=store, retriever=fs.FakeCandidateRetriever(CATALOG),
        ranker=fs.FakeRankerModel(), reranker=fs.FakeLlmReranker(),
        candidate_count=candidate_count, shortlist_size=shortlist_size)
    service.track_feature("f")
    return service


class CapturingRanker(fs.FakeRankerModel):
    def __init__(self):
        self.features = []

    def score(self, user_features, item):
        self.features.append(dict(user_features))
        return super().score(user_features, item)


class TestFreshnessV2(unittest.TestCase):
    def test_defaults_are_300_seconds_streaming_and_a_day_for_batch(self):
        self.assertEqual((fs.DEFAULT_STREAMING_TTL, fs.DEFAULT_BATCH_TTL), (300.0, 86400.0))
        store = fs.FeatureStore()
        store.materialize_online(value(1000.0, fs.STREAMING, entity="s"))
        store.materialize_online(value(1000.0, fs.BATCH, entity="b"))
        self.assertIsNotNone(store.get_online_fresh("s", "f", 1300.0))
        self.assertIsNone(store.get_online_fresh("s", "f", 1300.5))
        self.assertIsNotNone(store.get_online_fresh("b", "f", 1000.0 + 86400.0))
        self.assertIsNone(store.get_online_fresh("b", "f", 1000.0 + 86400.5))

    def test_a_value_at_its_limit_is_fresh_and_past_it_is_stale(self):
        store = fs.FeatureStore(streaming_ttl=60.0)
        store.materialize_online(value(100.0))
        self.assertEqual(3.0, store.get_online_fresh("u1", "f", 160.0).value)
        self.assertIsNone(store.get_online_fresh("u1", "f", 161.0))
        self.assertEqual(1, store.stale_reads)

    def test_the_category_picks_the_limit(self):
        store = fs.FeatureStore(streaming_ttl=10.0, batch_ttl=1000.0)
        store.materialize_online(value(0.0, fs.STREAMING, entity="s"))
        store.materialize_online(value(0.0, fs.BATCH, entity="b"))
        self.assertIsNone(store.get_online_fresh("s", "f", 500.0))
        self.assertIsNotNone(store.get_online_fresh("b", "f", 500.0))

    def test_missing_values_and_future_stamps(self):
        store = fs.FeatureStore()
        self.assertIsNone(store.get_online_fresh("nobody", "f", 10.0))
        self.assertEqual(0, store.stale_reads)  # missing is not stale
        store.materialize_online(value(500.0))
        self.assertIsNotNone(store.get_online_fresh("u1", "f", 100.0))  # negative age

    def test_get_online_still_returns_stale_values(self):
        store = fs.FeatureStore(streaming_ttl=1.0)
        store.materialize_online(value(0.0))
        self.assertEqual(3.0, store.get_online("u1", "f").value)

    def test_the_service_serves_a_stale_feature_as_missing(self):
        store = fs.FeatureStore(streaming_ttl=60.0)
        store.materialize_online(value(100.0, v=5.0))
        ranker = CapturingRanker()
        service = fs.RecommendationService(
            store=store, retriever=fs.FakeCandidateRetriever(CATALOG), ranker=ranker,
            reranker=fs.FakeLlmReranker(), candidate_count=3, shortlist_size=3)
        service.track_feature("f")
        service.recommend("u1", now=150.0)
        self.assertEqual({"f": 5.0}, ranker.features[0])
        ranker.features.clear()
        service.recommend("u1", now=200.0)
        self.assertEqual({"f": None}, ranker.features[0])
        ranker.features.clear()
        service.recommend("u1")  # no clock: v1 behavior, the old value is served
        self.assertEqual({"f": 5.0}, ranker.features[0])
    def test_the_service_serves_a_value_at_exactly_its_limit_and_not_past_it(self):
        store = fs.FeatureStore(streaming_ttl=300.0)
        store.materialize_online(value(1000.0, v=5.0))
        ranker = CapturingRanker()
        service = fs.RecommendationService(
            store=store, retriever=fs.FakeCandidateRetriever(CATALOG), ranker=ranker,
            reranker=fs.FakeLlmReranker(), candidate_count=2, shortlist_size=2)
        service.track_feature("f")
        service.recommend("u1", now=1300.0)
        self.assertEqual({"f": 5.0}, ranker.features[0])
        ranker.features.clear()
        service.recommend("u1", now=1300.5)
        self.assertEqual({"f": None}, ranker.features[0])

    def test_a_clock_of_zero_is_a_real_clock(self):
        store = fs.FeatureStore(streaming_ttl=300.0)
        store.materialize_online(value(-1000.0, v=5.0))  # age 1000 at now=0.0
        ranker = CapturingRanker()
        service = fs.RecommendationService(
            store=store, retriever=fs.FakeCandidateRetriever(CATALOG), ranker=ranker,
            reranker=fs.FakeLlmReranker(), candidate_count=2, shortlist_size=2)
        service.track_feature("f")
        service.recommend("u1", now=0.0)
        self.assertEqual({"f": None}, ranker.features[0])
        ranker.features.clear()
        service.recommend("u1")  # no clock at all: the old value is still served
        self.assertEqual({"f": 5.0}, ranker.features[0])


    def test_validation(self):
        for kwargs in ({"streaming_ttl": 0}, {"batch_ttl": 0}, {"streaming_ttl": -1.0}):
            with self.assertRaises(ValueError) as ctx:
                fs.FeatureStore(**kwargs)
            self.assertEqual("ttl values must be positive", str(ctx.exception))
        with self.assertRaises(ValueError):
            make_service(fs.FeatureStore()).recommend("", now=1.0)

    def test_v1_behavior_is_unchanged(self):
        store = fs.FeatureStore()
        stream = fs.StreamProcessor(store, fs.RollingWindowCounter(3600))
        for i in range(3):
            stream.process(fs.Event(user_id="u1", item_id="i%d" % i, kind="view", ts=100.0 + i))
        self.assertEqual(3.0, store.get_online("u1", "user_events_1h").value)
        self.assertEqual(1.0, store.point_in_time_join("u1", "user_events_1h", 100.0).value)
        results = make_service(store).recommend("u1")
        self.assertEqual(10, len(results))


if __name__ == "__main__":
    unittest.main()
