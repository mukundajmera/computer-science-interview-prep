"""B+Tree index, v2: adds deletion with rebalancing.

v1 supports insert, update-in-place, point search and range scans over the
linked leaves. Real indexes must also maintain themselves on DELETE (see
THEORY.md: every deleted row means an index update). v2 adds `delete(key)`:
borrow from a sibling leaf when one can spare a key, otherwise merge, prune
nodes that became empty, relink the leaf chain and collapse the root.

v1 splits can leave the tree unevenly deep (an internal node with one child
and no keys), so delete does not assume a perfectly balanced tree.

Separator invariant (kept from v1): in every internal node,
``keys[i]`` is the smallest key stored under ``children[i + 1]``. After a
delete the separators of each touched node are recomputed from its children.
"""
import bisect
from typing import Any, List, Optional, Tuple

class Node:
    def __init__(self, is_leaf: bool = False):
        self.is_leaf = is_leaf
        self.keys: List[Any] = []

class LeafNode(Node):
    def __init__(self):
        super().__init__(is_leaf=True)
        self.values: List[Any] = []
        self.next_leaf: Optional['LeafNode'] = None

class InternalNode(Node):
    def __init__(self):
        super().__init__(is_leaf=False)
        self.children: List[Node] = []

class BPlusTreeIndex:
    def __init__(self, order: int = 4):
        self.order = max(3, order)
        self.root: Node = LeafNode()

    # ---- v1: insert / search / range_scan (unchanged) ----

    def insert(self, key: Any, value: Any) -> None:
        root = self.root
        if len(root.keys) == self.order - 1:
            new_root = InternalNode()
            self.root = new_root
            new_root.children.append(root)
            self._split_child(new_root, 0)
            self._insert_non_full(new_root, key, value)
        else:
            self._insert_non_full(root, key, value)

    def _split_child(self, parent: InternalNode, index: int) -> None:
        child = parent.children[index]
        if child.is_leaf:
            self._split_leaf(parent, index, child) # type: ignore
        else:
            self._split_internal(parent, index, child) # type: ignore

    def _split_leaf(self, parent: InternalNode, index: int, leaf: LeafNode) -> None:
        new_leaf = LeafNode()
        mid = self.order // 2

        new_leaf.keys = leaf.keys[mid:]
        new_leaf.values = leaf.values[mid:]
        leaf.keys = leaf.keys[:mid]
        leaf.values = leaf.values[:mid]

        new_leaf.next_leaf = leaf.next_leaf
        leaf.next_leaf = new_leaf

        parent.children.insert(index + 1, new_leaf)
        parent.keys.insert(index, new_leaf.keys[0])

    def _split_internal(self, parent: InternalNode, index: int, internal: InternalNode) -> None:
        new_internal = InternalNode()
        mid = self.order // 2

        up_key = internal.keys[mid]

        new_internal.keys = internal.keys[mid + 1:]
        new_internal.children = internal.children[mid + 1:]

        internal.keys = internal.keys[:mid]
        internal.children = internal.children[:mid + 1]

        parent.children.insert(index + 1, new_internal)
        parent.keys.insert(index, up_key)

    def _insert_non_full(self, node: Node, key: Any, value: Any) -> None:
        if node.is_leaf:
            idx = bisect.bisect_left(node.keys, key)
            if idx < len(node.keys) and node.keys[idx] == key:
                node.values[idx] = value # type: ignore
            else:
                node.keys.insert(idx, key)
                node.values.insert(idx, value) # type: ignore
        else:
            idx = bisect.bisect_right(node.keys, key)
            child = node.children[idx] # type: ignore
            if len(child.keys) == self.order - 1:
                self._split_child(node, idx) # type: ignore
                if key >= node.keys[idx]:
                    idx += 1
            self._insert_non_full(node.children[idx], key, value) # type: ignore

    def search(self, key: Any) -> Optional[Any]:
        leaf = self._find_leaf(self.root, key)
        idx = bisect.bisect_left(leaf.keys, key)
        if idx < len(leaf.keys) and leaf.keys[idx] == key:
            return leaf.values[idx]
        return None

    def range_scan(self, start_key: Any, end_key: Any) -> List[Tuple[Any, Any]]:
        leaf = self._find_leaf(self.root, start_key)
        results = []
        while leaf:
            for i, k in enumerate(leaf.keys):
                if start_key <= k <= end_key:
                    results.append((k, leaf.values[i]))
                elif k > end_key:
                    return results
            leaf = leaf.next_leaf
        return results

    def _find_leaf(self, node: Node, key: Any) -> LeafNode:
        while not node.is_leaf:
            idx = bisect.bisect_right(node.keys, key)
            node = node.children[idx] # type: ignore
        return node # type: ignore

    # ---- v2: delete with rebalancing ----
    #
    # v1's split keeps internal occupancy loose (a split internal node can be
    # left with zero keys and one child), so delete does not try to enforce
    # classic internal occupancy. It keeps three simpler invariants:
    #   1. a non-root leaf holds at least order // 2 keys (borrow or merge),
    #   2. a non-root internal node never sits with zero keys (it is spliced
    #      out and replaced by its only child),
    #   3. separator keys are recomputed from the children after every
    #      structural change: keys[i] == smallest key under children[i + 1].

    def _min_leaf_keys(self) -> int:
        return self.order // 2

    def delete(self, key: Any) -> bool:
        """Remove key. Returns True if the key was present."""
        if not self._delete_from(self.root, key):
            return False
        # Collapse a root that lost all but one child (or all children).
        while not self.root.is_leaf:
            if len(self.root.children) == 0: # type: ignore
                self.root = LeafNode()
            elif len(self.root.children) == 1: # type: ignore
                self.root = self.root.children[0] # type: ignore
            else:
                break
        return True

    def _delete_from(self, node: Node, key: Any) -> bool:
        if node.is_leaf:
            idx = bisect.bisect_left(node.keys, key)
            if idx >= len(node.keys) or node.keys[idx] != key:
                return False
            node.keys.pop(idx)
            node.values.pop(idx) # type: ignore
            return True
        idx = bisect.bisect_right(node.keys, key)
        child = node.children[idx] # type: ignore
        if not self._delete_from(child, key):
            return False
        if child.is_leaf:
            self._rebalance_leaf(node, idx) # type: ignore
        else:
            if len(child.children) == 0: # type: ignore
                node.children.pop(idx) # type: ignore
            elif len(child.children) == 1: # type: ignore
                node.children[idx] = child.children[0] # type: ignore
        if node.children: # type: ignore
            self._refresh_separators(node) # type: ignore
        else:
            node.keys = []
        return True

    def _subtree_min(self, node: Node) -> Any:
        while not node.is_leaf:
            node = node.children[0] # type: ignore
        return node.keys[0]

    def _refresh_separators(self, node: InternalNode) -> None:
        node.keys = [self._subtree_min(c) for c in node.children[1:]]

    def _rebalance_leaf(self, parent: InternalNode, index: int) -> None:
        leaf = parent.children[index]
        if len(leaf.keys) >= self._min_leaf_keys():
            return
        left = parent.children[index - 1] if index > 0 else None
        right = parent.children[index + 1] if index + 1 < len(parent.children) else None
        if left is not None and left.is_leaf and len(left.keys) > self._min_leaf_keys():
            leaf.keys.insert(0, left.keys.pop())
            leaf.values.insert(0, left.values.pop()) # type: ignore
            return
        if right is not None and right.is_leaf and len(right.keys) > self._min_leaf_keys():
            leaf.keys.append(right.keys.pop(0))
            leaf.values.append(right.values.pop(0)) # type: ignore
            return
        # No sibling leaf can spare a key: merge. The combined leaf can never
        # overflow: leaf has at most min - 1 keys, the sibling at most min.
        if left is not None and left.is_leaf:
            left.keys.extend(leaf.keys)
            left.values.extend(leaf.values) # type: ignore
            left.next_leaf = leaf.next_leaf # type: ignore
            parent.children.pop(index)
        elif right is not None and right.is_leaf:
            leaf.keys.extend(right.keys)
            leaf.values.extend(right.values) # type: ignore
            leaf.next_leaf = right.next_leaf # type: ignore
            parent.children.pop(index + 1)
        elif not leaf.keys:
            # Empty leaf with no leaf sibling (v1 trees are not perfectly
            # height-balanced): drop it and relink the leaf chain.
            self._unlink_leaf(leaf)
            parent.children.pop(index)
        # A parent reduced to one child is spliced out by its own parent
        # (or collapsed at the root by delete()).

    def _unlink_leaf(self, dead: LeafNode) -> None:
        node = self.root
        while not node.is_leaf:
            node = node.children[0] # type: ignore
        prev = None
        while node is not None and node is not dead:
            prev = node
            node = node.next_leaf # type: ignore
        if prev is not None:
            prev.next_leaf = dead.next_leaf
