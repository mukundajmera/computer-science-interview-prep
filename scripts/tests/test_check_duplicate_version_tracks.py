from __future__ import annotations

import subprocess
import sys
import tempfile
import unittest
from pathlib import Path


REPO_ROOT = Path(__file__).resolve().parents[2]
SCRIPT = REPO_ROOT / "scripts" / "check_duplicate_version_tracks.py"


class DuplicateVersionTracksTest(unittest.TestCase):
    def run_script(self, root: Path) -> subprocess.CompletedProcess:
        return subprocess.run(
            [sys.executable, "-B", str(SCRIPT), "--root", str(root)],
            text=True,
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
            check=False,
        )

    def write_track(self, language_dir: Path, track: str, files: dict) -> None:
        for relative, content in files.items():
            path = language_dir / track / relative
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(content, encoding="utf-8")

    def test_identical_consecutive_tracks_warn_and_exit_zero(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            lang = Path(tmp) / "02-lld-projects" / "demo" / "python"
            self.write_track(lang, "v1-basic", {"app.py": "print('v1')\n"})
            self.write_track(lang, "v2-extended", {"app.py": "print('v1')\n"})
            result = self.run_script(Path(tmp))
            self.assertEqual(0, result.returncode, result.stderr)
            self.assertIn("WARN demo/python: v1-basic and v2-extended are identical",
                          result.stdout)

    def test_different_tracks_do_not_warn(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            lang = Path(tmp) / "02-lld-projects" / "demo" / "java"
            self.write_track(lang, "v1-basic", {"App.java": "class App {}\n"})
            self.write_track(lang, "v2-extended", {"App.java": "class App { /* v2 */ }\n"})
            result = self.run_script(Path(tmp))
            self.assertEqual(0, result.returncode, result.stderr)
            self.assertNotIn("WARN", result.stdout)
            self.assertIn("OK", result.stdout)

    def test_non_consecutive_versions_and_non_track_dirs_ignored(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            lang = Path(tmp) / "04-hld-projects" / "demo" / "python"
            # v1 and v3 are not consecutive, so no pair is compared.
            self.write_track(lang, "v1-basic", {"app.py": "same\n"})
            self.write_track(lang, "v3-optimized", {"app.py": "same\n"})
            # Not a version track at all.
            self.write_track(lang, "tests", {"app.py": "same\n"})
            result = self.run_script(Path(tmp))
            self.assertEqual(0, result.returncode, result.stderr)
            self.assertNotIn("WARN", result.stdout)


if __name__ == "__main__":
    unittest.main()
