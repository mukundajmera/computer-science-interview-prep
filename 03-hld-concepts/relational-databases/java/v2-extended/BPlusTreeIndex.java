package v2_extended;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * B+Tree index, v2: adds delete(key) with leaf borrow/merge, pruning of empty
 * nodes, leaf-chain relinking and root collapse. v1 splits can leave the tree
 * height-unbalanced, so delete works with any shape the v1 insert produces.
 */
public class BPlusTreeIndex<K extends Comparable<K>, V> {
    private int order;
    private Node root;

    public BPlusTreeIndex(int order) {
        this.order = Math.max(3, order);
        this.root = new LeafNode();
    }

    abstract class Node {
        boolean isLeaf;
        List<K> keys;

        Node(boolean isLeaf) {
            this.isLeaf = isLeaf;
            this.keys = new ArrayList<>();
        }
    }

    class LeafNode extends Node {
        List<V> values;
        LeafNode nextLeaf;

        LeafNode() {
            super(true);
            this.values = new ArrayList<>();
            this.nextLeaf = null;
        }
    }

    class InternalNode extends Node {
        List<Node> children;

        InternalNode() {
            super(false);
            this.children = new ArrayList<>();
        }
    }

    public void insert(K key, V value) {
        if (root.keys.size() == order - 1) {
            InternalNode newRoot = new InternalNode();
            newRoot.children.add(root);
            splitChild(newRoot, 0);
            root = newRoot;
            insertNonFull(newRoot, key, value);
        } else {
            insertNonFull(root, key, value);
        }
    }

    private void splitChild(InternalNode parent, int index) {
        Node child = parent.children.get(index);
        if (child.isLeaf) {
            splitLeaf(parent, index, (LeafNode) child);
        } else {
            splitInternal(parent, index, (InternalNode) child);
        }
    }

    private void splitLeaf(InternalNode parent, int index, LeafNode leaf) {
        LeafNode newLeaf = new LeafNode();
        int mid = order / 2;

        newLeaf.keys.addAll(leaf.keys.subList(mid, leaf.keys.size()));
        newLeaf.values.addAll(leaf.values.subList(mid, leaf.values.size()));

        leaf.keys.subList(mid, leaf.keys.size()).clear();
        leaf.values.subList(mid, leaf.values.size()).clear();

        newLeaf.nextLeaf = leaf.nextLeaf;
        leaf.nextLeaf = newLeaf;

        parent.children.add(index + 1, newLeaf);
        parent.keys.add(index, newLeaf.keys.get(0));
    }

    private void splitInternal(InternalNode parent, int index, InternalNode internal) {
        InternalNode newInternal = new InternalNode();
        int mid = order / 2;

        K upKey = internal.keys.get(mid);

        newInternal.keys.addAll(internal.keys.subList(mid + 1, internal.keys.size()));
        newInternal.children.addAll(internal.children.subList(mid + 1, internal.children.size()));

        internal.keys.subList(mid, internal.keys.size()).clear();
        internal.children.subList(mid + 1, internal.children.size()).clear();

        parent.children.add(index + 1, newInternal);
        parent.keys.add(index, upKey);
    }

    private void insertNonFull(Node node, K key, V value) {
        if (node.isLeaf) {
            LeafNode leaf = (LeafNode) node;
            int idx = Collections.binarySearch(leaf.keys, key);
            if (idx >= 0) {
                leaf.values.set(idx, value);
            } else {
                idx = -(idx + 1);
                leaf.keys.add(idx, key);
                leaf.values.add(idx, value);
            }
        } else {
            InternalNode internal = (InternalNode) node;
            int idx = Collections.binarySearch(internal.keys, key);
            if (idx < 0) {
                idx = -(idx + 1);
            } else {
                idx++;
            }
            Node child = internal.children.get(idx);
            if (child.keys.size() == order - 1) {
                splitChild(internal, idx);
                if (key.compareTo(internal.keys.get(idx)) >= 0) {
                    idx++;
                }
            }
            insertNonFull(internal.children.get(idx), key, value);
        }
    }

    public V search(K key) {
        LeafNode leaf = findLeaf(root, key);
        int idx = Collections.binarySearch(leaf.keys, key);
        if (idx >= 0) {
            return leaf.values.get(idx);
        }
        return null;
    }

    public List<Entry<K, V>> rangeScan(K startKey, K endKey) {
        LeafNode leaf = findLeaf(root, startKey);
        List<Entry<K, V>> results = new ArrayList<>();
        while (leaf != null) {
            for (int i = 0; i < leaf.keys.size(); i++) {
                K k = leaf.keys.get(i);
                if (k.compareTo(startKey) >= 0 && k.compareTo(endKey) <= 0) {
                    results.add(new Entry<>(k, leaf.values.get(i)));
                } else if (k.compareTo(endKey) > 0) {
                    return results;
                }
            }
            leaf = leaf.nextLeaf;
        }
        return results;
    }

    private LeafNode findLeaf(Node node, K key) {
        while (!node.isLeaf) {
            InternalNode internal = (InternalNode) node;
            int idx = Collections.binarySearch(internal.keys, key);
            if (idx < 0) {
                idx = -(idx + 1);
            } else {
                idx++;
            }
            node = internal.children.get(idx);
        }
        return (LeafNode) node;
    }

    // ---- v2: delete with rebalancing ----

    /** Keys of each leaf in leaf-chain order (for tests and teaching). */
    public List<List<K>> leafKeys() {
        Node node = root;
        while (!node.isLeaf) {
            node = ((InternalNode) node).children.get(0);
        }
        List<List<K>> out = new ArrayList<>();
        for (LeafNode leaf = (LeafNode) node; leaf != null; leaf = leaf.nextLeaf) {
            out.add(new ArrayList<>(leaf.keys));
        }
        return out;
    }

    /** Keys of each leaf in tree (depth-first) order; equals leafKeys() when the chain is intact. */
    public List<List<K>> leafKeysByTree() {
        List<List<K>> out = new ArrayList<>();
        collectLeaves(root, out);
        return out;
    }

    private void collectLeaves(Node node, List<List<K>> out) {
        if (node.isLeaf) {
            out.add(new ArrayList<>(node.keys));
            return;
        }
        for (Node child : ((InternalNode) node).children) {
            collectLeaves(child, out);
        }
    }


    private int minLeafKeys() {
        return order / 2;
    }

    public boolean delete(K key) {
        if (!deleteFrom(root, key)) {
            return false;
        }
        while (!root.isLeaf) {
            InternalNode r = (InternalNode) root;
            if (r.children.isEmpty()) {
                root = new LeafNode();
            } else if (r.children.size() == 1) {
                root = r.children.get(0);
            } else {
                break;
            }
        }
        return true;
    }

    private boolean deleteFrom(Node node, K key) {
        if (node.isLeaf) {
            LeafNode leaf = (LeafNode) node;
            int idx = Collections.binarySearch(leaf.keys, key);
            if (idx < 0) {
                return false;
            }
            leaf.keys.remove(idx);
            leaf.values.remove(idx);
            return true;
        }
        InternalNode internal = (InternalNode) node;
        int idx = Collections.binarySearch(internal.keys, key);
        if (idx < 0) {
            idx = -(idx + 1);
        } else {
            idx++;
        }
        Node child = internal.children.get(idx);
        if (!deleteFrom(child, key)) {
            return false;
        }
        if (child.isLeaf) {
            rebalanceLeaf(internal, idx);
        } else {
            InternalNode c = (InternalNode) child;
            if (c.children.isEmpty()) {
                internal.children.remove(idx);
            } else if (c.children.size() == 1) {
                internal.children.set(idx, c.children.get(0));
            }
        }
        if (!internal.children.isEmpty()) {
            refreshSeparators(internal);
        } else {
            internal.keys.clear();
        }
        return true;
    }

    private K subtreeMin(Node node) {
        while (!node.isLeaf) {
            node = ((InternalNode) node).children.get(0);
        }
        return node.keys.get(0);
    }

    private void refreshSeparators(InternalNode node) {
        List<K> fresh = new ArrayList<>();
        for (int i = 1; i < node.children.size(); i++) {
            fresh.add(subtreeMin(node.children.get(i)));
        }
        node.keys = fresh;
    }

    private void rebalanceLeaf(InternalNode parent, int index) {
        LeafNode leaf = (LeafNode) parent.children.get(index);
        if (leaf.keys.size() >= minLeafKeys()) {
            return;
        }
        Node left = index > 0 ? parent.children.get(index - 1) : null;
        Node right = index + 1 < parent.children.size() ? parent.children.get(index + 1) : null;
        if (left != null && left.isLeaf && left.keys.size() > minLeafKeys()) {
            LeafNode l = (LeafNode) left;
            leaf.keys.add(0, l.keys.remove(l.keys.size() - 1));
            leaf.values.add(0, l.values.remove(l.values.size() - 1));
            return;
        }
        if (right != null && right.isLeaf && right.keys.size() > minLeafKeys()) {
            LeafNode r = (LeafNode) right;
            leaf.keys.add(r.keys.remove(0));
            leaf.values.add(r.values.remove(0));
            return;
        }
        if (left != null && left.isLeaf) {
            LeafNode l = (LeafNode) left;
            l.keys.addAll(leaf.keys);
            l.values.addAll(leaf.values);
            l.nextLeaf = leaf.nextLeaf;
            parent.children.remove(index);
        } else if (right != null && right.isLeaf) {
            LeafNode r = (LeafNode) right;
            leaf.keys.addAll(r.keys);
            leaf.values.addAll(r.values);
            leaf.nextLeaf = r.nextLeaf;
            parent.children.remove(index + 1);
        } else if (leaf.keys.isEmpty()) {
            unlinkLeaf(leaf);
            parent.children.remove(index);
        }
    }

    private void unlinkLeaf(LeafNode dead) {
        Node node = root;
        while (!node.isLeaf) {
            node = ((InternalNode) node).children.get(0);
        }
        LeafNode prev = null;
        LeafNode cur = (LeafNode) node;
        while (cur != null && cur != dead) {
            prev = cur;
            cur = cur.nextLeaf;
        }
        if (prev != null) {
            prev.nextLeaf = dead.nextLeaf;
        }
    }

    public static class Entry<K, V> {
        public final K key;
        public final V value;

        public Entry(K key, V value) {
            this.key = key;
            this.value = value;
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (!(obj instanceof Entry)) return false;
            Entry<?, ?> other = (Entry<?, ?>) obj;
            return key.equals(other.key) && value.equals(other.value);
        }

        @Override
        public String toString() {
            return "Entry{" + key + "=" + value + "}";
        }
    }
}
