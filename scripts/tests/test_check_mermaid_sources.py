import os
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path


REPO_ROOT = Path(__file__).resolve().parents[2]
SCRIPT = REPO_ROOT / "scripts" / "check_mermaid_sources.py"


def init_repo(root: Path) -> None:
    subprocess.run(["git", "init", "-q"], cwd=str(root), check=True)


def stage_file(root: Path, relative: str, content: bytes) -> None:
    target = root / relative
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_bytes(content)
    subprocess.run(["git", "add", relative], cwd=str(root), check=True)


class MermaidSourcesCheckerTest(unittest.TestCase):
    def run_script(self, root: Path) -> subprocess.CompletedProcess:
        return subprocess.run(
            [sys.executable, str(SCRIPT), "--root", str(root)],
            text=True,
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
            check=False,
        )

    def test_valid_file_passes(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            init_repo(root)
            stage_file(root, "diagrams/a.mmd", b"flowchart TD\n    A --> B\n")

            result = self.run_script(root)

        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        self.assertIn("mermaid-sources: ok (1 files)", result.stdout)

    def test_fenced_file_reported_at_line_1_only_as_fenced(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            init_repo(root)
            stage_file(root, "a.mmd", b"```mermaid\nflowchart TD\n```\n")

            result = self.run_script(root)

        self.assertEqual(result.returncode, 1, result.stdout + result.stderr)
        self.assertIn("a.mmd:1: fenced:", result.stdout)
        self.assertNotIn("no-diagram-keyword", result.stdout)

    def test_empty_file_reported(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            init_repo(root)
            stage_file(root, "a.mmd", b"%% only a comment\n\n")

            result = self.run_script(root)

        self.assertEqual(result.returncode, 1, result.stdout + result.stderr)
        self.assertIn("a.mmd:1: empty:", result.stdout)

    def test_unknown_first_keyword_reported(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            init_repo(root)
            stage_file(root, "a.mmd", b"notadiagram TD\n    A --> B\n")

            result = self.run_script(root)

        self.assertEqual(result.returncode, 1, result.stdout + result.stderr)
        self.assertIn("a.mmd:1: no-diagram-keyword:", result.stdout)

    def test_crlf_file_reported(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            init_repo(root)
            stage_file(root, "a.mmd", b"flowchart TD\r\n    A --> B\r\n")

            result = self.run_script(root)

        self.assertEqual(result.returncode, 1, result.stdout + result.stderr)
        self.assertIn("a.mmd:1: crlf:", result.stdout)

    def test_repo_without_mmd_files_passes(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            init_repo(root)
            stage_file(root, "README.md", b"# readme\n")

            result = self.run_script(root)

        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        self.assertIn("mermaid-sources: ok (0 files)", result.stdout)

    def test_front_matter_with_valid_keyword_passes(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            init_repo(root)
            stage_file(root, "a.mmd", b"---\ntitle: Example\n---\nsequenceDiagram\n    A->>B: hi\n")

            result = self.run_script(root)

        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        self.assertIn("mermaid-sources: ok (1 files)", result.stdout)

    def run_render(self, root: Path, mmdc: str):
        env = dict(os.environ, MMDC_PATH=mmdc)
        return subprocess.run(
            [sys.executable, str(SCRIPT), "--root", str(root), "--render-all"],
            text=True,
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
            env=env,
            check=False,
        )

    def fake_mmdc(self, directory: Path) -> str:
        path = directory / "fake-mmdc"
        path.write_text(
            "#!/bin/sh\n"
            "[ \"$1\" = \"-V\" ] && exit 0\n"
            "if grep -q BROKEN \"$2\"; then echo 'Parse error in diagram' >&2; exit 1; fi\n"
            "cp \"$2\" \"$4\"\n",
            encoding="utf-8",
        )
        path.chmod(0o755)
        return str(path)

    def test_render_all_without_mmdc_is_blocked_not_pass(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            init_repo(root)
            stage_file(root, "a.mmd", b"flowchart TD\n    A --> B\n")

            result = self.run_render(root, str(root / "no-such-mmdc"))

        self.assertEqual(result.returncode, 3, result.stdout + result.stderr)
        self.assertIn("BLOCKED", result.stdout)
        self.assertNotIn("mermaid-sources: ok", result.stdout)

    def test_render_all_renders_files_and_fenced_blocks(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            init_repo(root)
            stage_file(root, "a.mmd", b"flowchart TD\n    A --> B\n")
            stage_file(root, "doc.md", b"# T\n\n```mermaid\nflowchart TD\n    X --> Y\n```\n\n```python\nx = 1\n```\n")
            fake = self.fake_mmdc(root)

            result = self.run_render(root, fake)

        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        self.assertIn("mermaid-render: 2/2 diagrams rendered", result.stdout)

    def test_render_all_reports_a_failing_diagram(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            init_repo(root)
            stage_file(root, "a.mmd", b"flowchart TD\n    A --> B\n")
            stage_file(root, "doc.md", b"```mermaid\nflowchart TD\n    BROKEN\n```\n")
            fake = self.fake_mmdc(root)

            result = self.run_render(root, fake)

        self.assertEqual(result.returncode, 1, result.stdout + result.stderr)
        self.assertIn("doc.md:1: render-failed: Parse error in diagram", result.stdout)
        self.assertIn("mermaid-render: 1/2 diagrams rendered", result.stdout)

    def test_default_run_does_not_render(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            init_repo(root)
            stage_file(root, "a.mmd", b"flowchart TD\n    A --> B\n")

            result = self.run_script(root)

        self.assertEqual(result.returncode, 0)
        self.assertNotIn("mermaid-render", result.stdout)


if __name__ == "__main__":
    unittest.main()
