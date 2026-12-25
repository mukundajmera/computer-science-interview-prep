"""Tests for the external link re-probe utility."""

import csv
import tempfile
import unittest
from pathlib import Path
from unittest import mock

from scripts.audit import link_check


class LinkCheckTests(unittest.TestCase):
    def test_classifies_http_statuses(self):
        self.assertEqual("dead", link_check._classify("404"))
        self.assertEqual("dead", link_check._classify("410"))
        self.assertEqual("blocked", link_check._classify("403"))
        self.assertEqual("blocked", link_check._classify("429"))
        self.assertEqual("ok", link_check._classify("204"))
        self.assertEqual("error", link_check._classify("error: timeout"))

    def test_checks_unique_urls_and_marks_removed_sources(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            evidence = root / link_check.INPUT_PATH.relative_to(link_check.ROOT)
            evidence.parent.mkdir(parents=True)
            with evidence.open("w", encoding="utf-8", newline="") as output:
                writer = csv.DictWriter(output, fieldnames=["link"])
                writer.writeheader()
                writer.writerows([{"link": "https://example.test/kept"}] * 2)
                writer.writerow({"link": "https://example.test/removed"})
            source = root / "docs/source.md"
            source.parent.mkdir(parents=True, exist_ok=True)
            source.write_text("[kept](https://example.test/kept)\n", encoding="utf-8")

            with mock.patch.object(link_check, "_request", side_effect=["200", "404"]) as request:
                rows = link_check.check_links(root)

        self.assertEqual(2, len(rows))
        kept = next(row for row in rows if row["url"].endswith("/kept"))
        removed = next(row for row in rows if row["url"].endswith("/removed"))
        self.assertEqual(("404", "dead"), (kept["status"], kept["class"]))
        self.assertEqual("removed-from-source", removed["class"])
        self.assertEqual(2, request.call_count)
        self.assertEqual("HEAD", request.call_args_list[0].args[1])
        self.assertEqual("GET", request.call_args_list[1].args[1])


if __name__ == "__main__":
    unittest.main()
