"""Tests for the file-system v1-basic track (the v2 and v3 tracks have their own marker files)."""
import importlib
import os
import sys

import pytest

_FOLDER = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "v1-basic"))
_BARE = ("file_system_entry", "file", "directory", "file_system")


def _load():
    """Import the v1 modules under their bare names, then put sys.modules back as it was."""
    saved = {n: sys.modules.pop(n) for n in _BARE if n in sys.modules}
    sys.path.insert(0, _FOLDER)
    try:
        mods = {n: importlib.import_module(n) for n in _BARE}
    finally:
        sys.path.remove(_FOLDER)
        for n in _BARE:
            sys.modules.pop(n, None)
        sys.modules.update(saved)
    return mods


_M = _load()
FileSystem = _M["file_system"].FileSystem
File = _M["file"].File
Directory = _M["directory"].Directory


def test_v1_file_content_append_and_extension():
    f = File("notes.txt", "Hello")
    f.append(" World")
    assert f.read() == "Hello World"
    assert f.get_size() == 11
    assert f.get_extension() == "txt"
    assert File("README").get_extension() == ""


def test_v1_invalid_file_names_are_rejected():
    with pytest.raises(ValueError):
        File("")
    with pytest.raises(ValueError):
        File("a/b.txt")


def test_v1_directory_rejects_duplicates_and_sums_sizes():
    d = Directory("docs")
    assert d.add_entry(File("a.txt", "1234567890"))
    assert d.add_entry(File("b.txt", "12345"))
    assert not d.add_entry(File("a.txt", "x"))
    assert d.get_size() == 15
    assert d.remove_entry("a.txt")
    assert d.get_size() == 5


def test_v1_directory_path_is_built_from_its_parents():
    home, user = Directory("home"), Directory("user")
    home.add_entry(user)
    f = File("a.txt")
    user.add_entry(f)
    assert f.path == "/home/user/a.txt"


def test_v1_get_instance_fails_because_the_root_has_an_empty_name():
    # Pinned as current behavior (a real defect): v1 builds the root as Directory(""), which the name check rejects.
    FileSystem.reset_instance()
    with pytest.raises(ValueError):
        FileSystem.get_instance()
    FileSystem.reset_instance()
