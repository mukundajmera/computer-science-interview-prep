#!/usr/bin/env python3
"""Compile every Java version folder into a temporary directory."""

import argparse
import os
import re
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path
from typing import List, Optional, Sequence, Tuple


MIN_JAVA_MAJOR = 11
COMPILE_TIMEOUT_SECONDS = 60
VERSION_DIR_PATTERN = re.compile(r"^v[0-9]")
SKIP_DIR_NAMES = frozenset({".git", "node_modules", "__pycache__"})


def parse_java_major(output: str) -> Optional[Tuple[int, str]]:
    """Extract the major version integer and raw version string from javac output."""
    match = re.search(r'version "([^"]+)"', output)
    if not match:
        match = re.search(r"\b(?:java|javac)\s+([0-9][^\s]*)", output)
    if not match:
        return None
    version = match.group(1)
    parts = version.split(".")
    try:
        if len(parts) > 1 and parts[0] == "1":
            return int(parts[1]), version
        return int(parts[0]), version
    except ValueError:
        return None


def find_javac() -> Tuple[Optional[str], Optional[str]]:
    """Return (javac_path, skip_reason) after verifying javac exists and is Java 11+."""
    javac_path = shutil.which("javac")
    if javac_path is None:
        return None, "javac not found"
    try:
        result = subprocess.run(
            [javac_path, "-version"],
            text=True,
            stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT,
            timeout=COMPILE_TIMEOUT_SECONDS,
            check=False,
        )
    except (OSError, subprocess.TimeoutExpired):
        return None, "javac not found"
    if result.returncode != 0:
        return None, "javac not found"
    parsed = parse_java_major(result.stdout.strip())
    if parsed is not None:
        major, version = parsed
        if major < MIN_JAVA_MAJOR:
            return None, "Java {}+ required, found {}".format(MIN_JAVA_MAJOR, version)
    return javac_path, None


def is_java_version_dir(path: Path) -> bool:
    """Return True if path matches */java/v<digit>*."""
    return (
        path.is_dir()
        and path.parent.name == "java"
        and VERSION_DIR_PATTERN.match(path.name) is not None
    )


def find_java_version_dirs(scan_root: Path, repo_root: Path) -> List[Path]:
    """Find all */java/v<digit>* directories under scan_root, excluding apps/."""
    resolved_scan = scan_root.resolve()
    resolved_repo = repo_root.resolve()
    apps_dir = (resolved_repo / "apps").resolve()

    if is_java_version_dir(resolved_scan):
        if resolved_scan == apps_dir or apps_dir in resolved_scan.parents:
            return []
        return [resolved_scan]

    matches: List[Path] = []
    for current_root, dirnames, _filenames in os.walk(str(resolved_scan)):
        current_path = Path(current_root)
        pruned: List[str] = []
        for dirname in sorted(dirnames):
            if dirname in SKIP_DIR_NAMES:
                continue
            child = current_path / dirname
            if child == apps_dir or (current_path == resolved_scan and dirname == "apps"):
                continue
            pruned.append(dirname)
        dirnames[:] = pruned

        if is_java_version_dir(current_path):
            matches.append(current_path)
    return sorted(matches)


def java_source_files(folder: Path) -> List[Path]:
    """Return all .java files under folder in deterministic sorted order."""
    return sorted(path for path in folder.rglob("*.java") if path.is_file())


def first_error_line(output: str, returncode: int) -> str:
    """Return the first javac error line from combined compiler output."""
    lines = [line.strip() for line in output.splitlines() if line.strip()]
    for line in lines:
        if "error:" in line:
            return line
    if lines:
        return lines[0]
    return "javac exited with code {}".format(returncode)


def compile_folder(
    javac_path: str,
    folder: Path,
    timeout: int = COMPILE_TIMEOUT_SECONDS,
) -> Optional[str]:
    """Compile all .java files in folder into a temporary directory.

    Returns None on success or an error line string on failure.
    """
    sources = java_source_files(folder)
    if not sources:
        return None
    relative_sources = [src.relative_to(folder).as_posix() for src in sources]
    with tempfile.TemporaryDirectory(prefix="java-all-compile-") as temp_dir:
        command = [javac_path, "-d", temp_dir] + relative_sources
        try:
            result = subprocess.run(
                command,
                cwd=str(folder),
                text=True,
                stdout=subprocess.PIPE,
                stderr=subprocess.STDOUT,
                timeout=timeout,
                check=False,
            )
        except subprocess.TimeoutExpired:
            return "timed out after {}s".format(timeout)
        except OSError as exc:
            return str(exc)
        if result.returncode != 0:
            return first_error_line(result.stdout, result.returncode)
    return None


def display_folder(folder: Path, repo_root: Path, scan_root: Path) -> str:
    """Format a folder path relative to repo_root or scan_root for reporting."""
    resolved_folder = folder.resolve()
    for base in (repo_root.resolve(), scan_root.resolve()):
        try:
            rel = resolved_folder.relative_to(base)
            text = rel.as_posix()
            if text and text != ".":
                return text
        except ValueError:
            continue
    return resolved_folder.as_posix()


def parse_args(argv: Sequence[str]) -> argparse.Namespace:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "path",
        nargs="?",
        default=None,
        help="Optional directory path to limit the scan.",
    )
    return parser.parse_args(argv)


def main(argv: Optional[Sequence[str]] = None) -> int:
    args = parse_args(sys.argv[1:] if argv is None else argv)
    repo_root = Path(__file__).resolve().parents[1]

    if args.path is not None:
        candidate = Path(args.path)
        if candidate.is_absolute() or candidate.exists():
            scan_root = candidate.resolve()
        else:
            scan_root = (repo_root / candidate).resolve()
        if not scan_root.exists():
            print("java-all-compile: error: path not found: {}".format(args.path), file=sys.stderr)
            return 2
    else:
        scan_root = repo_root

    javac_path, skip_reason = find_javac()
    if javac_path is None:
        print("java-all-compile: skipped ({})".format(skip_reason))
        return 0

    folders = [
        folder
        for folder in find_java_version_dirs(scan_root, repo_root)
        if java_source_files(folder)
    ]

    failures: List[Tuple[str, str]] = []
    for folder in folders:
        error = compile_folder(javac_path, folder, timeout=COMPILE_TIMEOUT_SECONDS)
        if error is not None:
            label = display_folder(folder, repo_root, scan_root)
            print("FAIL {}: {}".format(label, error))
            failures.append((label, error))

    total = len(folders)
    if failures:
        print("java-all-compile: FAIL ({} of {} folders)".format(len(failures), total))
        return 1
    print("java-all-compile: ok ({} folders)".format(total))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
