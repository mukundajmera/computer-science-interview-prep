package tests;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import v1_simple.BPlusTreeIndex;

import java.util.List;

public class BPlusTreeIndexTest {

    @Test
    public void testInsertAndSearch() {
        BPlusTreeIndex<Integer, String> tree = new BPlusTreeIndex<>(4);
        tree.insert(10, "A");
        tree.insert(20, "B");
        tree.insert(5, "C");

        assertEquals("A", tree.search(10));
        assertEquals("B", tree.search(20));
        assertEquals("C", tree.search(5));
        assertNull(tree.search(15));
    }

    @Test
    public void testUpdateExistingKey() {
        BPlusTreeIndex<Integer, String> tree = new BPlusTreeIndex<>(3);
        tree.insert(1, "Old");
        tree.insert(1, "New");

        assertEquals("New", tree.search(1));
    }

    @Test
    public void testNodeSplit() {
        BPlusTreeIndex<Integer, String> tree = new BPlusTreeIndex<>(3);
        for (int i = 1; i <= 10; i++) {
            tree.insert(i, "Val_" + i);
        }

        for (int i = 1; i <= 10; i++) {
            assertEquals("Val_" + i, tree.search(i));
        }
    }

    @Test
    public void testRangeScan() {
        BPlusTreeIndex<Integer, String> tree = new BPlusTreeIndex<>(4);
        tree.insert(10, "A");
        tree.insert(20, "B");
        tree.insert(30, "C");
        tree.insert(40, "D");
        tree.insert(50, "E");

        List<BPlusTreeIndex.Entry<Integer, String>> results = tree.rangeScan(20, 45);
        assertEquals(3, results.size());
        assertEquals(new BPlusTreeIndex.Entry<>(20, "B"), results.get(0));
        assertEquals(new BPlusTreeIndex.Entry<>(30, "C"), results.get(1));
        assertEquals(new BPlusTreeIndex.Entry<>(40, "D"), results.get(2));
    }

    @Test
    public void testRangeScanEmpty() {
        BPlusTreeIndex<Integer, String> tree = new BPlusTreeIndex<>(4);
        tree.insert(10, "A");
        tree.insert(20, "B");

        List<BPlusTreeIndex.Entry<Integer, String>> results = tree.rangeScan(30, 50);
        assertTrue(results.isEmpty());
    }

    private static int minInternalKeys(Object node) throws Exception {
        java.lang.reflect.Field kf = node.getClass().getSuperclass().getDeclaredField("keys");
        kf.setAccessible(true);
        java.util.List<?> keys = (java.util.List<?>) kf.get(node);
        if (!node.getClass().getSimpleName().equals("InternalNode")) {
            return Integer.MAX_VALUE;
        }
        java.lang.reflect.Field cf = node.getClass().getDeclaredField("children");
        cf.setAccessible(true);
        java.util.List<?> children = (java.util.List<?>) cf.get(node);
        assertEquals(keys.size() + 1, children.size());
        int min = keys.size();
        for (Object c : children) {
            min = Math.min(min, minInternalKeys(c));
        }
        return min;
    }

    private static Object rootOf(BPlusTreeIndex<Integer, Integer> tree) throws Exception {
        java.lang.reflect.Field f = BPlusTreeIndex.class.getDeclaredField("root");
        f.setAccessible(true);
        return f.get(tree);
    }

    @Test
    public void testNoInternalNodeIsLeftEmptyAfterInserts() throws Exception {
        for (int order = 4; order <= 8; order++) {
            BPlusTreeIndex<Integer, Integer> tree = new BPlusTreeIndex<>(order);
            for (int i = 0; i < 300; i++) {
                tree.insert(i, i);
                // After every insert: an empty node can appear right after a split.
                assertTrue(minInternalKeys(rootOf(tree)) >= 1, "order " + order + " insert " + i);
            }
            for (int i = 0; i < 300; i++) {
                assertEquals(Integer.valueOf(i), tree.search(i));
            }
        }
    }

    @Test
    public void testOrderFourInsertOneToTenRootAndHalves() throws Exception {
        BPlusTreeIndex<Integer, Integer> tree = new BPlusTreeIndex<>(4);
        for (int i = 1; i <= 10; i++) {
            tree.insert(i, i);
        }
        Object root = rootOf(tree);
        java.lang.reflect.Field kf = root.getClass().getSuperclass().getDeclaredField("keys");
        kf.setAccessible(true);
        assertEquals(java.util.List.of(5), kf.get(root));
        java.lang.reflect.Field cf = root.getClass().getDeclaredField("children");
        cf.setAccessible(true);
        java.util.List<?> kids = (java.util.List<?>) cf.get(root);
        assertEquals(java.util.List.of(3), kf.get(kids.get(0)));
        assertEquals(java.util.List.of(7, 9), kf.get(kids.get(1)));
    }
}
