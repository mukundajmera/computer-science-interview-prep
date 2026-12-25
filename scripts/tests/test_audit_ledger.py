"""Tests for the audit ledger CLI and its exact-once slice files."""
import csv
import sys
import tempfile
import unittest
from pathlib import Path
from unittest import mock

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "scripts" / "audit"))
import ledger  # noqa: E402


class AuditLedgerTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.root = Path(self.temp.name)
        self.audit = self.root / ledger.AUDIT
        (self.audit / "sample").mkdir(parents=True)
        (self.audit / "recheck/slices").mkdir(parents=True)
        with (self.audit / "FINDINGS-INDEX.csv").open("w", newline="", encoding="utf-8") as handle:
            writer = csv.DictWriter(handle, fieldnames=ledger.INDEX_FIELDS)
            writer.writeheader()
            writer.writerow({"rank": 1, "severity": "P1", "theme": "Theme", "id": "P1-SAMPLE-01-F01", "section": "sample", "report": "sample/P1-SAMPLE-01.md", "page": "/a/", "check": "1"})
        (self.audit / "sample/P1-SAMPLE-01.md").write_text(
            "| P1-SAMPLE-01-F01 | `/a/` | 1 | P1 | Evidence | Fix `apps/portal/src/a.tsx` |\n",
            encoding="utf-8")
        (self.audit / "sample/P2-SAMPLE-01.md").write_text(
            "## New findings\n\n| ID | Page | Check | Severity | Evidence | Recommended fix |\n|---|---|---|---|---|---|\n"
            "| P2-SAMPLE-01-N01 | `/b/` | 2 | P2 | Evidence | Change prose |\n\n## Still failing\n",
            encoding="utf-8")
        self.coverage = [("sample-01", "sample", ["P1-SAMPLE-01"], None, None, True)]
        self.patcher = mock.patch.object(ledger, "SLICES", self.coverage)
        self.patcher.start()
        ledger.init_ledger(self.root)

    def tearDown(self):
        self.patcher.stop()
        self.temp.cleanup()

    def test_init_and_validate(self):
        self.assertEqual(ledger.validate(self.root), "2 findings, 1 slices, 0 unassigned, 0 duplicates")
        self.assertEqual(len(ledger._read_ledger(self.root)), 2)

    def test_set_guards_and_syncs(self):
        with self.assertRaisesRegex(ValueError, "requires evidence"):
            ledger.set_row(self.root, "sample-01", "P1-SAMPLE-01-F01", "closed", "")
        with self.assertRaisesRegex(ValueError, "requires --fix-location"):
            ledger.set_row(self.root, "sample-01", "P1-SAMPLE-01-F01", "open", "verified")
        ledger.set_row(self.root, "sample-01", "P1-SAMPLE-01-F01", "open", "verified", "portal")
        self.assertEqual(ledger._read_ledger(self.root)[0]["fix_location"], "portal")
        self.assertEqual(ledger.validate(self.root), "2 findings, 1 slices, 0 unassigned, 0 duplicates")

    def test_merge_requires_known_statuses(self):
        with mock.patch.object(ledger, "ROOT", self.root):
            self.assertEqual(ledger.main(["merge", "--out", "recheck/STATUS.csv"]), 1)
        for row in ledger._read_ledger(self.root):
            ledger.set_row(self.root, "sample-01", row["id"], "closed", "fixture evidence")
        with mock.patch.object(ledger, "ROOT", self.root):
            self.assertEqual(ledger.main(["merge", "--out", "recheck/STATUS.csv"]), 0)
        self.assertEqual(len(ledger._csv_read(self.audit / "recheck/STATUS.csv")), 2)

    def test_select_open_all_and_fix_location_reads_slices(self):
        ledger.set_row(self.root, "sample-01", "P1-SAMPLE-01-F01", "open", "verified", "portal")
        self.assertEqual(ledger.select_open(self.root, "all"), ["P1-SAMPLE-01-F01"])
        self.assertEqual(ledger.select_open(self.root, "all", "portal"), ["P1-SAMPLE-01-F01"])
        self.assertEqual(ledger.select_open(self.root, "all", "content"), [])


if __name__ == "__main__":
    unittest.main()
