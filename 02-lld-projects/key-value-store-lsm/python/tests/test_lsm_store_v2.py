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


class LsmV2Test(StoreCase):
    """v2-extended: threshold is required, SSTable names use time_ns, no crash hooks, no compaction."""

    @classmethod
    def setUpClass(cls):
        cls.mod = load_track("v2-extended", "lsm_store_v2")

    def test_reaching_the_threshold_flushes_a_sorted_sstable_and_clears_the_wal(self):
        store = self.open(2)
        store.put("b", "2")
        self.assertTrue(os.path.exists(os.path.join(self.dir, "wal.log")))
        store.put("a", "1")
        self.assertEqual(len(self.ssts()), 1)
        self.assertEqual(self.read(self.ssts()[0]), "a=1\nb=2\n")
        self.assertFalse(os.path.exists(os.path.join(self.dir, "wal.log")))
        self.assertEqual(store.mem_table, {})
        self.assertEqual((store.get("a"), store.get("b")), ("1", "2"))

    def test_newest_sstable_wins_also_after_reopening(self):
        store = self.open(2)
        store.put("a", "old")
        store.put("b", "1")
        store.put("a", "new")
        store.put("c", "1")
        self.age_ssts()
        self.assertEqual(store.get("a"), "new")
        reopened = self.open(2)
        self.assertEqual(reopened.get("a"), "new")
        self.assertEqual((reopened.get("b"), reopened.get("c")), ("1", "1"))

    def test_tombstone_in_a_newer_sstable_hides_an_older_value(self):
        store = self.open(2)
        store.put("a", "1")
        store.put("b", "1")
        store.delete("a")
        store.put("c", "1")
        self.age_ssts()
        self.assertIsNone(store.get("a"))
        self.assertIsNone(self.open(2).get("a"))
        self.assertIn("a=<TOMBSTONE>\n", "".join(self.read(n) for n in self.ssts()))

    def test_v2_never_compacts_sstables_pile_up(self):
        # Pinned as current behavior: v3 merges at the third sstable; v2 keeps every file.
        store = self.open(2)
        for i in range(8):
            store.put("k%d" % i, "v")
        self.assertEqual(len(self.ssts()), 4)
        self.assertFalse(any(n.endswith("_compacted.sst") for n in self.ssts()))

    def test_unflushed_writes_and_deletes_are_replayed_from_the_wal(self):
        store = self.open(10)
        store.put("a", "1")
        store.put("b", "2")
        store.delete("b")
        reopened = self.open(10)
        self.assertEqual(reopened.get("a"), "1")
        self.assertIsNone(reopened.get("b"))
        self.assertEqual(reopened.mem_table["b"], "<TOMBSTONE>")

    def test_recovery_skips_lines_without_an_equals_sign_and_keeps_equals_in_values(self):
        store = self.open(10)
        store.put("a", "x=y")
        self.append_wal("garbage line\n")
        self.append_wal("b=2\n")
        reopened = self.open(10)
        self.assertEqual(reopened.get("a"), "x=y")
        self.assertEqual(reopened.get("b"), "2")
        self.assertEqual(len(reopened.mem_table), 2)

    def test_a_key_containing_equals_is_misread_after_recovery(self):
        # Pinned as current behavior: the file format is "key=value", so key "a=b" comes back as key "a".
        store = self.open(10)
        store.put("a=b", "v")
        self.assertEqual(store.get("a=b"), "v")
        reopened = self.open(10)
        self.assertIsNone(reopened.get("a=b"))
        self.assertEqual(reopened.get("a"), "b=v")

    def test_threshold_is_required_and_there_are_no_crash_hooks(self):
        # Pinned as current behavior: v1 defaults the threshold to 100 and has flush/wal crash hooks.
        with self.assertRaises(TypeError):
            self.mod.LSMStore(self.dir)
        store = self.open(2)
        self.assertFalse(hasattr(store, "flush_crash_point"))
        self.assertFalse(hasattr(store, "wal_crash_point"))

    def test_reading_through_a_deleted_sstable_raises_in_v2(self):
        # Pinned as current behavior: v1 skips a missing sstable file; v2 lets FileNotFoundError out.
        store = self.open(2)
        store.put("a", "1")
        store.put("b", "2")
        os.remove(os.path.join(self.dir, self.ssts()[0]))
        with self.assertRaises(FileNotFoundError):
            store.get("a")

    def test_unknown_key_is_none_on_an_empty_and_on_a_flushed_store(self):
        store = self.open(2)
        self.assertIsNone(store.get("x"))
        store.put("a", "1")
        store.put("b", "2")
        self.assertIsNone(store.get("x"))


if __name__ == "__main__":
    unittest.main()
