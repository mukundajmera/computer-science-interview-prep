import importlib.util
import os
import random

_PATH = os.path.join(os.path.dirname(__file__), '..', 'v2-extended', 'b_plus_tree_index.py')
_spec = importlib.util.spec_from_file_location("b_plus_tree_index_v2", _PATH)
_module = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(_module)
BPlusTreeIndex = _module.BPlusTreeIndex


def _leaf_chain(tree):
    node = tree.root
    while not node.is_leaf:
        node = node.children[0]
    shapes = []
    while node is not None:
        shapes.append(list(node.keys))
        node = node.next_leaf
    return shapes


def _leaves_in_tree_order(node, out):
    if node.is_leaf:
        out.append(list(node.keys))
    else:
        for c in node.children:
            _leaves_in_tree_order(c, out)
    return out


def _build(order, keys):
    tree = BPlusTreeIndex(order=order)
    for k in keys:
        tree.insert(k, "v" + str(k))
    return tree


def test_delete_existing_key_returns_true_and_removes_it():
    tree = _build(4, [1, 2, 3])
    assert tree.delete(2) is True
    assert tree.search(2) is None
    assert tree.search(1) == "v1"
    assert tree.search(3) == "v3"


def test_delete_missing_key_returns_false_and_changes_nothing():
    tree = _build(4, range(10))
    before = tree.range_scan(0, 99)
    assert tree.delete(42) is False
    assert tree.range_scan(0, 99) == before


def test_delete_from_empty_tree_returns_false():
    assert BPlusTreeIndex(order=3).delete(1) is False


def test_delete_keeps_range_scan_sorted_and_complete():
    tree = _build(3, range(30))
    for k in (0, 5, 6, 7, 15, 29):
        assert tree.delete(k) is True
    expected = [(k, "v" + str(k)) for k in range(30) if k not in (0, 5, 6, 7, 15, 29)]
    assert tree.range_scan(-1, 100) == expected


def test_delete_every_key_leaves_a_reusable_empty_tree():
    tree = _build(3, range(25))
    for k in range(25):
        assert tree.delete(k) is True
    assert tree.range_scan(-1, 100) == []
    assert tree.root.is_leaf
    tree.insert(7, "again")
    assert tree.search(7) == "again"


def test_delete_in_reverse_and_random_order_matches_a_dict():
    for order in (3, 4, 5, 7):
        for seed in range(5):
            rng = random.Random(seed * 10 + order)
            keys = list(range(60))
            tree = _build(order, rng.sample(keys, 60))
            ref = dict((k, "v" + str(k)) for k in keys)
            for k in rng.sample(keys, 60):
                assert tree.delete(k) is True
                ref.pop(k)
                assert tree.range_scan(-1, 100) == sorted(ref.items())
                chain = _leaf_chain(tree)
                assert chain == _leaves_in_tree_order(tree.root, [])
                assert all(len(leaf) > 0 for leaf in chain) or len(chain) == 1
                for probe in (k, k + 1, k - 1):
                    assert tree.search(probe) == ref.get(probe)


def test_reinsert_after_delete():
    tree = _build(4, range(20))
    for k in range(0, 20, 2):
        tree.delete(k)
    tree.insert(4, "back")
    assert tree.search(4) == "back"
    assert tree.search(6) is None


def test_deleting_the_smallest_key_of_a_leaf_does_not_break_routing():
    tree = _build(3, range(20))
    for k in (4, 8, 12):
        tree.delete(k)
    for k in range(20):
        assert tree.search(k) == (None if k in (4, 8, 12) else "v" + str(k))


def test_borrow_from_the_right_sibling_has_exact_shape():
    # Current-behavior pin (order 4, a leaf keeps at least 2 keys).
    tree = _build(4, range(1, 9))
    assert _leaf_chain(tree) == [[1, 2], [3, 4], [5, 6], [7, 8]]
    tree.delete(1)
    assert _leaf_chain(tree) == [[2, 3, 4], [5, 6], [7, 8]]
    tree.delete(2)
    assert _leaf_chain(tree) == [[3, 4], [5, 6], [7, 8]]


def test_borrow_from_the_left_sibling_and_merge_have_exact_shape():
    tree = _build(4, range(1, 11))
    tree.delete(5)
    assert _leaf_chain(tree) == [[1, 2], [3, 4, 6], [7, 8], [9, 10]]
    tree.delete(6)
    assert _leaf_chain(tree) == [[1, 2], [3, 4], [7, 8], [9, 10]]
    tree.delete(7)
    assert _leaf_chain(tree) == [[1, 2], [3, 4], [8, 9, 10]]


def test_order_five_leaf_at_exactly_the_minimum_is_not_rebalanced():
    tree = _build(5, range(1, 9))
    tree.delete(1)
    tree.delete(2)
    assert _leaf_chain(tree) == [[3, 4], [5, 6, 7, 8]]
    assert tree.delete(8) is True
    assert _leaf_chain(tree) == [[3, 4], [5, 6, 7]]


def test_underfull_last_leaf_merges_into_its_left_sibling_and_root_collapses():
    # Only the left sibling exists for the last leaf, so only it can lend or merge.
    tree = _build(5, range(5))
    assert _leaf_chain(tree) == [[0, 1], [2, 3, 4]]
    assert tree.delete(4) is True
    assert _leaf_chain(tree) == [[0, 1], [2, 3]]
    assert tree.root.is_leaf is False
    assert tree.delete(3) is True
    assert _leaf_chain(tree) == [[0, 1, 2]]
    assert tree.root.is_leaf is True
    assert tree.search(2) == "v2"


def test_root_collapses_to_a_leaf_when_deletes_empty_the_tree():
    tree = _build(4, range(1, 5))
    assert tree.root.is_leaf is False
    for k in (1, 2, 3):
        assert tree.delete(k) is True
    assert tree.root.is_leaf is True
    assert tree.delete(4) is True
    assert tree.root.is_leaf is True
    assert _leaf_chain(tree) == [[]]
    assert tree.delete(4) is False


def test_insert_same_key_twice_keeps_the_newest_value():
    tree = _build(4, range(10))
    tree.insert(5, "new")
    assert tree.search(5) == "new"
    assert tree.delete(5) is True
    assert tree.search(5) is None


def test_range_scan_includes_both_boundary_keys():
    tree = _build(3, range(10))
    tree.delete(4)
    assert [k for k, _ in tree.range_scan(0, 9)] == [0, 1, 2, 3, 5, 6, 7, 8, 9]
    assert [k for k, _ in tree.range_scan(2, 6)] == [2, 3, 5, 6]
    assert [k for k, _ in tree.range_scan(4, 4)] == []


def test_delete_returns_exactly_true_or_false():
    tree = _build(4, range(5))
    assert tree.delete(99) is False
    assert tree.delete(-1) is False
    assert tree.delete(0) is True
    assert tree.delete(0) is False


def test_internal_delete_helper_returns_exact_booleans():
    # delete() only uses truthiness, so pin the helper's own contract directly.
    tree = _build(4, range(10))
    assert tree._delete_from(tree.root, 99) is False
    assert tree._delete_from(tree.root, 3) is True
    leaf = tree._find_leaf(tree.root, 0)
    assert tree._delete_from(leaf, 12345) is False
