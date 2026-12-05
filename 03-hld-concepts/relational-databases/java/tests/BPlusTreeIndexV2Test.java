package tests;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import v2_extended.BPlusTreeIndex;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

public class BPlusTreeIndexV2Test {

    private BPlusTreeIndex<Integer, String> build(int order, List<Integer> keys) {
        BPlusTreeIndex<Integer, String> tree = new BPlusTreeIndex<>(order);
        for (int k : keys) {
            tree.insert(k, "v" + k);
        }
        return tree;
    }

    private List<Integer> range(int from, int to) {
        List<Integer> out = new ArrayList<>();
        for (int i = from; i < to; i++) {
            out.add(i);
        }
        return out;
    }

    private List<Integer> scanKeys(BPlusTreeIndex<Integer, String> tree) {
        List<Integer> out = new ArrayList<>();
        for (BPlusTreeIndex.Entry<Integer, String> e : tree.rangeScan(-1, 1000)) {
            out.add(e.key);
        }
        return out;
    }

    @Test
    public void testDeleteExistingKeyReturnsTrueAndRemovesIt() {
        BPlusTreeIndex<Integer, String> tree = build(4, range(1, 4));
        assertTrue(tree.delete(2));
        assertNull(tree.search(2));
        assertEquals("v1", tree.search(1));
        assertEquals("v3", tree.search(3));
    }

    @Test
    public void testDeleteMissingKeyReturnsFalseAndChangesNothing() {
        BPlusTreeIndex<Integer, String> tree = build(4, range(0, 10));
        List<Integer> before = scanKeys(tree);
        assertFalse(tree.delete(42));
        assertEquals(before, scanKeys(tree));
    }

    @Test
    public void testDeleteFromEmptyTreeReturnsFalse() {
        assertFalse(new BPlusTreeIndex<Integer, String>(3).delete(1));
    }

    @Test
    public void testDeleteKeepsRangeScanSortedAndComplete() {
        BPlusTreeIndex<Integer, String> tree = build(3, range(0, 30));
        int[] gone = {0, 5, 6, 7, 15, 29};
        List<Integer> expected = range(0, 30);
        for (int k : gone) {
            assertTrue(tree.delete(k));
            expected.remove(Integer.valueOf(k));
        }
        assertEquals(expected, scanKeys(tree));
    }

    @Test
    public void testDeleteEveryKeyLeavesAReusableEmptyTree() {
        BPlusTreeIndex<Integer, String> tree = build(3, range(0, 25));
        for (int k = 0; k < 25; k++) {
            assertTrue(tree.delete(k));
        }
        assertTrue(scanKeys(tree).isEmpty());
        tree.insert(7, "again");
        assertEquals("again", tree.search(7));
    }

    @Test
    public void testRandomDeleteOrderMatchesAMap() {
        int[] orders = {3, 4, 5, 7};
        for (int order : orders) {
            for (int seed = 0; seed < 5; seed++) {
                Random rng = new Random(seed * 10 + order);
                List<Integer> keys = range(0, 60);
                List<Integer> insertOrder = new ArrayList<>(keys);
                Collections.shuffle(insertOrder, rng);
                BPlusTreeIndex<Integer, String> tree = build(order, insertOrder);
                Map<Integer, String> ref = new TreeMap<>();
                for (int k : keys) {
                    ref.put(k, "v" + k);
                }
                List<Integer> deleteOrder = new ArrayList<>(keys);
                Collections.shuffle(deleteOrder, rng);
                for (int k : deleteOrder) {
                    assertTrue(tree.delete(k));
                    ref.remove(k);
                    assertEquals(new ArrayList<>(ref.keySet()), scanKeys(tree));
                    List<List<Integer>> chain = tree.leafKeys();
                    assertEquals(tree.leafKeysByTree(), chain);
                    if (chain.size() > 1) {
                        for (List<Integer> leaf : chain) {
                            assertFalse(leaf.isEmpty());
                        }
                    }
                    for (int probe = k - 1; probe <= k + 1; probe++) {
                        assertEquals(ref.get(probe), tree.search(probe));
                    }
                }
            }
        }
    }

    @Test
    public void testReinsertAfterDelete() {
        BPlusTreeIndex<Integer, String> tree = build(4, range(0, 20));
        for (int k = 0; k < 20; k += 2) {
            tree.delete(k);
        }
        tree.insert(4, "back");
        assertEquals("back", tree.search(4));
        assertNull(tree.search(6));
    }

    @Test
    public void testDeletingTheSmallestKeyOfALeafDoesNotBreakRouting() {
        BPlusTreeIndex<Integer, String> tree = build(3, range(0, 20));
        Map<Integer, Boolean> gone = new HashMap<>();
        for (int k : new int[]{4, 8, 12}) {
            tree.delete(k);
            gone.put(k, true);
        }
        for (int k = 0; k < 20; k++) {
            assertEquals(gone.containsKey(k) ? null : "v" + k, tree.search(k));
        }
    }

    private List<List<Integer>> shape(Integer[]... leaves) {
        List<List<Integer>> out = new ArrayList<>();
        for (Integer[] leaf : leaves) {
            out.add(Arrays.asList(leaf));
        }
        return out;
    }

    @Test
    public void testBorrowFromTheRightSiblingHasExactShape() {
        BPlusTreeIndex<Integer, String> tree = build(4, range(1, 9));
        assertEquals(shape(new Integer[]{1, 2}, new Integer[]{3, 4}, new Integer[]{5, 6}, new Integer[]{7, 8}), tree.leafKeys());
        tree.delete(1);
        assertEquals(shape(new Integer[]{2, 3, 4}, new Integer[]{5, 6}, new Integer[]{7, 8}), tree.leafKeys());
        tree.delete(2);
        assertEquals(shape(new Integer[]{3, 4}, new Integer[]{5, 6}, new Integer[]{7, 8}), tree.leafKeys());
    }

    @Test
    public void testBorrowFromTheLeftSiblingAndMergeHaveExactShape() {
        BPlusTreeIndex<Integer, String> tree = build(4, range(1, 11));
        tree.delete(5);
        assertEquals(shape(new Integer[]{1, 2}, new Integer[]{3, 4, 6}, new Integer[]{7, 8}, new Integer[]{9, 10}), tree.leafKeys());
        tree.delete(6);
        assertEquals(shape(new Integer[]{1, 2}, new Integer[]{3, 4}, new Integer[]{7, 8}, new Integer[]{9, 10}), tree.leafKeys());
        tree.delete(7);
        assertEquals(shape(new Integer[]{1, 2}, new Integer[]{3, 4}, new Integer[]{8, 9, 10}), tree.leafKeys());
    }

    @Test
    public void testOrderFiveLeafAtExactlyTheMinimumIsNotRebalanced() {
        BPlusTreeIndex<Integer, String> tree = build(5, range(1, 9));
        tree.delete(1);
        tree.delete(2);
        assertEquals(shape(new Integer[]{3, 4}, new Integer[]{5, 6, 7, 8}), tree.leafKeys());
        assertTrue(tree.delete(8));
        assertEquals(shape(new Integer[]{3, 4}, new Integer[]{5, 6, 7}), tree.leafKeys());
    }

    @Test
    public void testUnderfullLastLeafMergesIntoItsLeftSiblingAndRootCollapses() {
        BPlusTreeIndex<Integer, String> tree = build(5, range(0, 5));
        assertEquals(shape(new Integer[]{0, 1}, new Integer[]{2, 3, 4}), tree.leafKeys());
        assertTrue(tree.delete(4));
        assertEquals(shape(new Integer[]{0, 1}, new Integer[]{2, 3}), tree.leafKeys());
        assertTrue(tree.delete(3));
        assertEquals(shape(new Integer[]{0, 1, 2}), tree.leafKeys());
        assertEquals("v2", tree.search(2));
    }

    @Test
    public void testRootCollapsesToALeafWhenDeletesEmptyTheTree() {
        BPlusTreeIndex<Integer, String> tree = build(4, range(1, 5));
        assertEquals(2, tree.leafKeys().size());
        for (int k = 1; k <= 3; k++) {
            assertTrue(tree.delete(k));
        }
        assertEquals(shape(new Integer[]{4}), tree.leafKeys());
        assertTrue(tree.delete(4));
        assertEquals(1, tree.leafKeys().size());
        assertTrue(tree.leafKeys().get(0).isEmpty());
        assertFalse(tree.delete(4));
    }

    @Test
    public void testInsertSameKeyTwiceKeepsTheNewestValue() {
        BPlusTreeIndex<Integer, String> tree = build(4, range(0, 10));
        tree.insert(5, "new");
        assertEquals("new", tree.search(5));
        assertTrue(tree.delete(5));
        assertNull(tree.search(5));
    }

    @Test
    public void testRangeScanIncludesBothBoundaryKeys() {
        BPlusTreeIndex<Integer, String> tree = build(3, range(0, 10));
        tree.delete(4);
        List<Integer> all = new ArrayList<>();
        for (BPlusTreeIndex.Entry<Integer, String> e : tree.rangeScan(0, 9)) {
            all.add(e.key);
        }
        assertEquals(Arrays.asList(0, 1, 2, 3, 5, 6, 7, 8, 9), all);
        assertEquals(4, tree.rangeScan(2, 6).size());
        assertTrue(tree.rangeScan(4, 4).isEmpty());
    }

    @Test
    public void testLeafKeysReturnsADefensiveCopy() {
        BPlusTreeIndex<Integer, String> tree = build(4, range(0, 8));
        List<List<Integer>> before = tree.leafKeys();
        List<List<Integer>> snapshot = new ArrayList<>();
        for (List<Integer> leaf : before) {
            snapshot.add(new ArrayList<>(leaf));
        }
        for (List<Integer> leaf : before) {
            leaf.clear();
        }
        before.clear();
        assertEquals(snapshot, tree.leafKeys());
        assertEquals(snapshot, tree.leafKeysByTree());
        for (int k = 0; k < 8; k++) {
            assertEquals("v" + k, tree.search(k));
        }
    }

    @Test
    public void testDeleteReturnsExactlyTrueOrFalse() {
        BPlusTreeIndex<Integer, String> tree = build(4, range(0, 5));
        assertFalse(tree.delete(99));
        assertFalse(tree.delete(-1));
        assertTrue(tree.delete(0));
        assertFalse(tree.delete(0));
    }
}
