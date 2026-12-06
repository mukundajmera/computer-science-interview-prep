import pytest
import sys
import os

# Add to sys.path to resolve imports correctly
sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v1-simple')))

from b_plus_tree_index import BPlusTreeIndex

def test_insert_and_search():
    tree = BPlusTreeIndex(order=4)
    tree.insert(10, "A")
    tree.insert(20, "B")
    tree.insert(5, "C")

    assert tree.search(10) == "A"
    assert tree.search(20) == "B"
    assert tree.search(5) == "C"
    assert tree.search(15) is None

def test_update_existing_key():
    tree = BPlusTreeIndex(order=3)
    tree.insert(1, "Old")
    tree.insert(1, "New")

    assert tree.search(1) == "New"

def test_node_split():
    tree = BPlusTreeIndex(order=3)
    for i in range(1, 11):
        tree.insert(i, f"Val_{i}")

    for i in range(1, 11):
        assert tree.search(i) == f"Val_{i}"

def test_range_scan():
    tree = BPlusTreeIndex(order=4)
    data = [(10, "A"), (20, "B"), (30, "C"), (40, "D"), (50, "E")]
    for k, v in data:
        tree.insert(k, v)

    res = tree.range_scan(20, 45)
    assert res == [(20, "B"), (30, "C"), (40, "D")]

def test_range_scan_empty():
    tree = BPlusTreeIndex(order=4)
    data = [(10, "A"), (20, "B")]
    for k, v in data:
        tree.insert(k, v)

    res = tree.range_scan(30, 50)
    assert res == []

def test_large_insertions():
    tree = BPlusTreeIndex(order=5)
    for i in range(100):
        tree.insert(i, str(i))
    for i in range(100):
        assert tree.search(i) == str(i)


def _shape(node):
    if node.is_leaf:
        return list(node.keys)
    return [list(node.keys), [_shape(c) for c in node.children]]


def _internals(node):
    if node.is_leaf:
        return []
    out = [node]
    for c in node.children:
        out += _internals(c)
    return out


def test_order_four_internal_split_keeps_keys_in_both_halves():
    # Hand-worked: inserting 1..10 at order 4 splits the full internal node
    # [3, 5, 7] around 5, leaving [3] on the left and [7, 9] on the right.
    tree = BPlusTreeIndex(order=4)
    for i in range(1, 11):
        tree.insert(i, i)
    assert _shape(tree.root) == [
        [5],
        [[[3], [[1, 2], [3, 4]]], [[7, 9], [[5, 6], [7, 8], [9, 10]]]],
    ]


@pytest.mark.parametrize("order", [4, 5, 6, 7, 8])
def test_no_internal_node_is_left_empty_after_any_insert(order):
    # Checked after every insert, because an empty internal node can appear
    # right after a split and be filled again by later inserts. Only order 4
    # was affected before the fix (orders 5 and up are regression guards).
    tree = BPlusTreeIndex(order=order)
    for i in range(300):
        tree.insert(i, i)
        for node in _internals(tree.root):
            assert len(node.keys) >= 1, (order, i)
            assert len(node.children) == len(node.keys) + 1
    assert [k for k, _ in tree.range_scan(0, 299)] == list(range(300))


def test_order_three_still_finds_every_key():
    # Order 3 cannot give both halves a key (a full internal node has 2 keys,
    # one moves up), so only lookup and scan are pinned here.
    tree = BPlusTreeIndex(order=3)
    for i in range(300):
        tree.insert(i, i)
    assert all(tree.search(i) == i for i in range(300))
    assert [k for k, _ in tree.range_scan(0, 299)] == list(range(300))
