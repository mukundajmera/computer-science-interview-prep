import importlib.util
import os
import shutil
import sys
import tempfile
import unittest
from typing import List

HERE = os.path.dirname(os.path.abspath(__file__))


def load_track(folder: str, name: str):
    """Load one version folder under a unique module name so v1 is never tested by mistake."""
    path = os.path.join(HERE, "..", folder, "lsm_store.py")
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    sys.modules[name] = module
    spec.loader.exec_module(module)
    return module


class StoreCase(unittest.TestCase):
    mod = None

    def setUp(self):
        self.dir = tempfile.mkdtemp(prefix="lsm_test_")
        self.addCleanup(shutil.rmtree, self.dir, True)

    def open(self, threshold: int = 2):
        return self.mod.LSMStore(self.dir, threshold)

    def ssts(self) -> List[str]:
        return sorted(f for f in os.listdir(self.dir) if f.endswith(".sst"))

    def age_ssts(self) -> None:
        """Give every sstable a distinct, increasing mtime in name order so reopen order is deterministic."""
        for i, name in enumerate(sorted(self.ssts(), key=lambda n: os.path.getmtime(os.path.join(self.dir, n)))):
            os.utime(os.path.join(self.dir, name), (1000 + i, 1000 + i))

    def read(self, name: str) -> str:
        with open(os.path.join(self.dir, name)) as f:
            return f.read()

    def append_wal(self, text: str) -> None:
        with open(os.path.join(self.dir, "wal.log"), "a") as f:
            f.write(text)


class LsmV3Test(StoreCase):
    """v3-optimized: merges sstables at the third one, bloom filter per sstable, crash hooks after the file write."""

    @classmethod
    def setUpClass(cls):
        cls.mod = load_track("v3-optimized", "lsm_store_v3")

    def _three_flushes(self):
        store = self.open(2)
        store.put("a", "old")
        store.put("b", "1")
        self.age_ssts()
        store.put("a", "new")
        store.put("c", "1")
        self.age_ssts()
        return store

    def test_two_sstables_are_kept_and_the_third_triggers_a_merge(self):
        store = self._three_flushes()
        self.assertEqual(len(self.ssts()), 2)
        store.delete("b")
        store.put("d", "1")
        names = self.ssts()
        self.assertEqual(len(names), 1)
        self.assertTrue(names[0].endswith("_compacted.sst"))
        self.assertEqual(self.read(names[0]), "a=new\nb=<TOMBSTONE>\nc=1\nd=1\n")
        self.assertEqual(len(store.ss_tables), 1)
        self.assertEqual(list(store.bloom_filters), store.ss_tables)

    def test_values_survive_the_merge_and_a_reopen(self):
        store = self._three_flushes()
        store.delete("b")
        store.put("d", "1")
        for s in (store, self.open(2)):
            self.assertEqual(s.get("a"), "new")
            self.assertIsNone(s.get("b"))
            self.assertEqual((s.get("c"), s.get("d")), ("1", "1"))

    def test_bloom_hash_is_the_character_sum_modulo_64_and_collisions_still_read_correctly(self):
        store = self.open(2)
        self.assertEqual(store._get_bloom_hash("ab"), (97 + 98) % 64)
        self.assertEqual(store._get_bloom_hash("zz"), (122 + 122) % 64)  # 52; a modulus of 32 would give 20
        self.assertEqual(store._get_bloom_hash("ab"), store._get_bloom_hash("ba"))
        store.put("ab", "1")
        store.put("zz", "2")
        self.assertIsNone(store.get("ba"))  # filter says maybe, the file scan says no
        self.assertEqual(store.get("ab"), "1")

    def test_a_zeroed_bloom_filter_hides_a_stored_key(self):
        # Pinned as current behavior: get() trusts the in-memory filter, so a wrong filter means a lost read.
        store = self.open(2)
        store.put("a", "1")
        store.put("b", "2")
        path = store.ss_tables[0]
        self.assertEqual(store.get("a"), "1")
        store.bloom_filters[path] = 0
        self.assertIsNone(store.get("a"))

    def test_flush_crash_keeps_the_wal_and_reopening_flushes_the_same_data_again(self):
        store = self.open(2)
        store.put("a", "1")

        def crash():
            raise RuntimeError("Flush failed")

        store.flush_crash_point = crash
        with self.assertRaises(RuntimeError):
            store.put("b", "2")
        self.assertEqual(len(self.ssts()), 1)  # the sstable was written before the hook ran
        self.assertTrue(os.path.exists(os.path.join(self.dir, "wal.log")))
        reopened = self.open(2)
        # Pinned as current behavior: recovery replays the WAL and flushes it again, so the same two keys
        # now sit in two sstables.
        self.assertEqual(len(self.ssts()), 2)
        self.assertEqual((reopened.get("a"), reopened.get("b")), ("1", "2"))

    def test_append_crash_fires_before_the_wal_write_and_loses_nothing_earlier(self):
        store = self.open(5)
        store.put("a", "1")

        def crash():
            raise RuntimeError("Append failed")

        store.append_crash_point = crash
        with self.assertRaises(RuntimeError):
            store.put("b", "2")
        self.assertIsNone(store.get("b"))
        reopened = self.open(5)
        self.assertEqual(reopened.get("a"), "1")
        self.assertIsNone(reopened.get("b"))

    def test_wal_replay_and_delete_work_as_in_v2(self):
        store = self.open(10)
        store.put("a", "x=y")
        store.put("b", "2")
        store.delete("b")
        self.append_wal("garbage line\n")
        reopened = self.open(10)
        self.assertEqual(reopened.get("a"), "x=y")
        self.assertIsNone(reopened.get("b"))

    def test_threshold_is_required(self):
        with self.assertRaises(TypeError):
            self.mod.LSMStore(self.dir)


if __name__ == "__main__":
    unittest.main()
