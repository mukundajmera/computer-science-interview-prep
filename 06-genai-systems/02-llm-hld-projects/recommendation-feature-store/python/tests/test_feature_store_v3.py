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


fs = _load("feature_store_v3_indexed", "../v3-optimized/feature_store.py")


def value(ts, v, entity="u1", feature="f"):
    return fs.FeatureValue(entity_id=entity, feature=feature, value=v, ts=ts, category=fs.BATCH)


def reference_join(log, entity, feature, as_of):
    """Hand-written scan: latest ts <= as_of, first logged wins a tie."""
    best = None
    for item in log:
        if item.entity_id == entity and item.feature == feature and item.ts <= as_of:
            if best is None or item.ts > best.ts:
                best = item
    return best


class TestIndexedJoinV3(unittest.TestCase):
    def test_latest_value_at_or_before_the_time(self):
        store = fs.FeatureStore()
        for ts, v in ((100.0, 1.0), (200.0, 2.0), (300.0, 3.0)):
            store.log_offline(value(ts, v))
        self.assertIsNone(store.point_in_time_join("u1", "f", 99.9))
        self.assertEqual(1.0, store.point_in_time_join("u1", "f", 100.0).value)
        self.assertEqual(1.0, store.point_in_time_join("u1", "f", 199.9).value)
        self.assertEqual(2.0, store.point_in_time_join("u1", "f", 200.0).value)
        self.assertEqual(3.0, store.point_in_time_join("u1", "f", 10000.0).value)

    def test_out_of_order_appends_are_found_at_their_sorted_position(self):
        store = fs.FeatureStore()
        for ts, v in ((300.0, 3.0), (100.0, 1.0), (200.0, 2.0)):
            store.log_offline(value(ts, v))
        self.assertEqual(2.0, store.point_in_time_join("u1", "f", 250.0).value)
        self.assertEqual(1.0, store.point_in_time_join("u1", "f", 150.0).value)
        self.assertEqual(3.0, store.point_in_time_join("u1", "f", 300.0).value)

    def test_equal_timestamps_keep_the_first_logged_value(self):
        store = fs.FeatureStore()
        for v in (7.0, 8.0, 9.0):
            store.log_offline(value(100.0, v))
        store.log_offline(value(50.0, 1.0))
        self.assertEqual(7.0, store.point_in_time_join("u1", "f", 100.0).value)
        self.assertEqual(7.0, store.point_in_time_join("u1", "f", 500.0).value)

    def test_entities_and_features_do_not_mix(self):
        store = fs.FeatureStore()
        store.log_offline(value(100.0, 1.0, entity="u1", feature="f"))
        store.log_offline(value(100.0, 2.0, entity="u2", feature="f"))
        store.log_offline(value(100.0, 3.0, entity="u1", feature="g"))
        self.assertEqual(1.0, store.point_in_time_join("u1", "f", 100.0).value)
        self.assertEqual(2.0, store.point_in_time_join("u2", "f", 100.0).value)
        self.assertEqual(3.0, store.point_in_time_join("u1", "g", 100.0).value)
        self.assertIsNone(store.point_in_time_join("u3", "f", 100.0))
        self.assertIsNone(store.point_in_time_join("u1", "h", 100.0))

    def test_matches_a_plain_scan_on_a_shuffled_log(self):
        stamps = [10.0, 30.0, 20.0, 30.0, 50.0, 40.0, 20.0, 60.0, 10.0, 50.0]
        store = fs.FeatureStore()
        log = []
        for n, ts in enumerate(stamps):
            item = value(ts, float(n), entity="u%d" % (n % 2), feature="f%d" % (n % 3))
            store.log_offline(item)
            log.append(item)
        for entity in ("u0", "u1"):
            for feature in ("f0", "f1", "f2"):
                for as_of in (5.0, 10.0, 15.0, 20.0, 30.0, 45.0, 50.0, 60.0, 99.0):
                    expected = reference_join(log, entity, feature, as_of)
                    got = store.point_in_time_join(entity, feature, as_of)
                    self.assertIs(expected, got)

    def test_training_row_uses_one_join_per_feature(self):
        store = fs.FeatureStore()
        store.log_offline(value(100.0, 1.0))
        store.log_offline(value(300.0, 3.0))
        calls = []
        original = store.point_in_time_join

        def counting(entity, feature, as_of):
            calls.append(feature)
            return original(entity, feature, as_of)

        store.point_in_time_join = counting
        row = store.training_row("u1", ["f", "missing"], as_of=250.0)
        self.assertEqual({"f": 1.0, "missing": None}, row)
        self.assertEqual(["f", "missing"], calls)

    def test_failure_path_no_leakage_before_the_first_log(self):
        store = fs.FeatureStore()
        store.log_offline(value(1000.0, 5.0))
        self.assertIsNone(store.point_in_time_join("u1", "f", 10.0))
        self.assertEqual({"f": None}, store.training_row("u1", ["f"], as_of=10.0))
        self.assertEqual({"f": 5.0}, store.training_row("u1", ["f"], as_of=1000.0))

    def test_the_flat_log_still_records_every_append(self):
        store = fs.FeatureStore()
        store.log_offline(value(2.0, 1.0))
        store.log_offline(value(1.0, 2.0))
        self.assertEqual([2.0, 1.0], [item.ts for item in store._offline_log])

    def test_training_row_boundaries_use_the_exact_as_of(self):
        store = fs.FeatureStore()
        store.log_offline(value(5.0, 1.0, entity="e", feature="x"))
        store.log_offline(value(6.0, 2.0, entity="e", feature="x"))
        self.assertEqual({"x": 1.0}, store.training_row("e", ["x"], 5))
        self.assertEqual({"x": None}, store.training_row("e", ["x"], 4))
        self.assertEqual({"x": 2.0}, store.training_row("e", ["x"], 6))
        store.log_offline(value(100.0, 7.0, entity="e", feature="y"))
        store.log_offline(value(100.5, 8.0, entity="e", feature="y"))
        self.assertEqual({"y": 7.0}, store.training_row("e", ["y"], 100.0))
        self.assertEqual({"y": None}, store.training_row("e", ["y"], 99.9))
        self.assertEqual({"y": 8.0}, store.training_row("e", ["y"], 100.5))


if __name__ == "__main__":
    unittest.main()
