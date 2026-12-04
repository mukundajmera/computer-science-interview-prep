"""Tests for the v2-variant DFS and BFS tree iterators."""
from pathlib import Path
import importlib.util

PATTERN_DIR = Path(__file__).resolve().parents[2]


def load_module(name: str, rel_path: str):
    spec = importlib.util.spec_from_file_location(name, PATTERN_DIR / rel_path)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module


tree_v2 = load_module("tree_v2", "python/v2-variant/tree_iterator.py")


def build_tree():
    root = tree_v2.TreeNode("A")
    b = tree_v2.TreeNode("B")
    c = tree_v2.TreeNode("C")
    root.add_child(b).add_child(c)
    b.add_child(tree_v2.TreeNode("D")).add_child(tree_v2.TreeNode("E"))
    return root


def test_dfs_is_pre_order():
    names = [n.name for n in build_tree().dfs_iterator()]
    assert names == ["A", "B", "D", "E", "C"]


def test_bfs_is_level_order():
    names = [n.name for n in build_tree().bfs_iterator()]
    assert names == ["A", "B", "C", "D", "E"]


def test_single_node_and_none_root():
    leaf = tree_v2.TreeNode("solo")
    assert [n.name for n in leaf.dfs_iterator()] == ["solo"]
    assert [n.name for n in leaf.bfs_iterator()] == ["solo"]
    assert list(tree_v2.DfsIterator(None)) == []
    assert list(tree_v2.BfsIterator(None)) == []


def test_exhausted_iterator_raises_stop_iteration():
    it = build_tree().dfs_iterator()
    for _ in range(5):
        next(it)
    try:
        next(it)
    except StopIteration:
        return
    raise AssertionError("expected StopIteration")
