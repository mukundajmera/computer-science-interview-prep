import contextlib
import io
import os
import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path
from typing import Dict, Optional
from unittest import mock


REPO_ROOT = Path(__file__).resolve().parents[2]
SCRIPTS_DIR = REPO_ROOT / "scripts"
SCRIPT = SCRIPTS_DIR / "check_java_all_compile.py"

if str(SCRIPTS_DIR) not in sys.path:
    sys.path.insert(0, str(SCRIPTS_DIR))

import check_java_all_compile  # noqa: E402


class CheckJavaAllCompileTest(unittest.TestCase):
    def run_script(
        self,
        *args: str,
        env: Optional[Dict[str, str]] = None,
    ) -> subprocess.CompletedProcess:
        return subprocess.run(
            [sys.executable, str(SCRIPT)] + list(args),
            cwd=str(REPO_ROOT),
            env=env,
            text=True,
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
            check=False,
        )

    def test_skips_cleanly_when_javac_missing(self) -> None:
        with tempfile.TemporaryDirectory() as empty_bin, tempfile.TemporaryDirectory() as scan_dir:
            env = os.environ.copy()
            env["PATH"] = empty_bin
            result = self.run_script(scan_dir, env=env)

        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        self.assertEqual(result.stdout.strip(), "java-all-compile: skipped (javac not found)")

    def test_skips_cleanly_when_java_version_below_11(self) -> None:
        fake_result = subprocess.CompletedProcess(
            args=["javac", "-version"],
            returncode=0,
            stdout="javac 1.8.0_402\n",
            stderr="",
        )
        buf = io.StringIO()
        with tempfile.TemporaryDirectory() as scan_dir:
            with mock.patch("shutil.which", return_value="/usr/bin/javac"), mock.patch(
                "subprocess.run", return_value=fake_result
            ), contextlib.redirect_stdout(buf):
                code = check_java_all_compile.main([scan_dir])

        self.assertEqual(code, 0)
        self.assertIn("java-all-compile: skipped (Java 11+ required", buf.getvalue())

    def test_ignores_apps_directory_and_non_version_folders(self) -> None:
        with tempfile.TemporaryDirectory() as scan_dir:
            root = Path(scan_dir)
            good_dir = root / "topic" / "java" / "v1-basic"
            apps_dir = root / "apps" / "demo" / "java" / "v1-basic"
            other_dir = root / "topic" / "java" / "tests"
            for directory in (good_dir, apps_dir, other_dir):
                directory.mkdir(parents=True)
                (directory / "Sample.java").write_text("class Sample {}\n", encoding="utf-8")

            found = check_java_all_compile.find_java_version_dirs(root, root)

        self.assertEqual(found, [good_dir.resolve()])

    @unittest.skipIf(shutil.which("javac") is None, "javac not installed")
    def test_compiles_good_and_reports_bad_java_folders(self) -> None:
        with tempfile.TemporaryDirectory() as scan_dir:
            root = Path(scan_dir)
            good_dir = root / "good-topic" / "java" / "v1-basic"
            bad_dir = root / "bad-topic" / "java" / "v2-broken"
            good_dir.mkdir(parents=True)
            bad_dir.mkdir(parents=True)

            (good_dir / "Good.java").write_text(
                "public class Good {\n"
                "    public static int value() { return 42; }\n"
                "}\n",
                encoding="utf-8",
            )
            (bad_dir / "Bad.java").write_text(
                "public class Bad {\n"
                "    public static void main(String[] args) {\n"
                "        int x = \"not an int\";\n"
                "    }\n"
                "}\n",
                encoding="utf-8",
            )

            result = self.run_script(scan_dir)
            class_files = list(root.rglob("*.class"))

        self.assertEqual(result.returncode, 1, result.stdout + result.stderr)
        self.assertIn("FAIL bad-topic/java/v2-broken:", result.stdout)
        self.assertNotIn("FAIL good-topic/java/v1-basic:", result.stdout)
        self.assertTrue(
            result.stdout.strip().endswith("java-all-compile: FAIL (1 of 2 folders)"),
            result.stdout,
        )
        self.assertEqual(class_files, [])

    @unittest.skipIf(shutil.which("javac") is None, "javac not installed")
    def test_passing_folder_returns_zero_and_leaves_no_class_files(self) -> None:
        with tempfile.TemporaryDirectory() as scan_dir:
            root = Path(scan_dir)
            good_dir = root / "good-topic" / "java" / "v1-basic"
            good_dir.mkdir(parents=True)
            (good_dir / "Good.java").write_text(
                "public class Good {\n"
                "    public static void main(String[] args) {}\n"
                "}\n",
                encoding="utf-8",
            )

            result = self.run_script(scan_dir)
            class_files = list(root.rglob("*.class"))

        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        self.assertEqual(result.stdout.strip(), "java-all-compile: ok (1 folders)")
        self.assertEqual(class_files, [])


if __name__ == "__main__":
    unittest.main()
