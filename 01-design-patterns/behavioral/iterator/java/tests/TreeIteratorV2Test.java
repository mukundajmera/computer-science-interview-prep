import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;

import iterator.v2.TreeIteratorDemo.*;

/**
 * Tests for the v2-variant DFS and BFS tree iterators.
 */
public class TreeIteratorV2Test {

    private TreeNode buildTree() {
        TreeNode root = new TreeNode("A");
        TreeNode b = new TreeNode("B");
        TreeNode c = new TreeNode("C");
        root.addChild(b).addChild(c);
        b.addChild(new TreeNode("D")).addChild(new TreeNode("E"));
        return root;
    }

    private List<String> names(Iterator<TreeNode> it) {
        List<String> out = new ArrayList<>();
        while (it.hasNext()) {
            out.add(it.next().getName());
        }
        return out;
    }

    @Test
    @DisplayName("DFS visits nodes in pre-order")
    void testDfsPreOrder() {
        assertEquals(List.of("A", "B", "D", "E", "C"), names(buildTree().dfsIterator()));
    }

    @Test
    @DisplayName("BFS visits nodes level by level")
    void testBfsLevelOrder() {
        assertEquals(List.of("A", "B", "C", "D", "E"), names(buildTree().bfsIterator()));
    }

    @Test
    @DisplayName("A single node and a null root are handled")
    void testSingleNodeAndNullRoot() {
        TreeNode leaf = new TreeNode("solo");
        assertEquals(List.of("solo"), names(leaf.dfsIterator()));
        assertEquals(List.of("solo"), names(leaf.bfsIterator()));
        assertFalse(new DfsIterator(null).hasNext());
        assertFalse(new BfsIterator(null).hasNext());
    }

    @Test
    @DisplayName("An exhausted iterator throws NoSuchElementException")
    void testExhaustedIteratorThrows() {
        Iterator<TreeNode> it = buildTree().bfsIterator();
        names(it);
        assertThrows(NoSuchElementException.class, it::next);
    }
}
