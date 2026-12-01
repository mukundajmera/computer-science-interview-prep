import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

/** Mirrors python/tests/test_v2.py: same cases and expected values. */
public class TrieV2Test {

    @Test
    public void testInsertAndAutocompleteTopK() {
        Trie t = new Trie(2);
        t.insert("apple", 10);
        t.insert("app", 20);
        t.insert("apricot", 5);
        assertEquals(List.of("app", "apple"), t.autocomplete("ap"));
    }

    @Test
    public void testUpdateFrequency() {
        Trie t = new Trie(2);
        t.insert("apple", 10);
        t.insert("app", 20);
        t.insert("apricot", 5);
        t.insert("apricot", 30);  // update apricot frequency to be highest
        assertEquals(List.of("apricot", "app"), t.autocomplete("ap"));
    }

    @Test
    public void testNoMatch() {
        Trie t = new Trie(10);
        t.insert("apple", 10);
        assertEquals(List.of(), t.autocomplete("b"));
    }

    @Test
    public void testExactMatch() {
        Trie t = new Trie(10);
        t.insert("apple", 10);
        assertEquals(List.of("apple"), t.autocomplete("apple"));
    }

    @Test
    public void testDecay() {
        Trie t = new Trie(2);
        t.insert("apple", 10);
        t.insert("app", 20);
        t.decay(0.5);
        List<WordFreq> nodeTopK = t.root.children.get('a').children.get('p').topK;
        assertEquals(2, nodeTopK.size());
        assertEquals("app", nodeTopK.get(0).word);
        assertEquals(10, nodeTopK.get(0).frequency);
        assertEquals("apple", nodeTopK.get(1).word);
        assertEquals(5, nodeTopK.get(1).frequency);
    }

    @Test
    public void testDecayDrop() {
        Trie t = new Trie(2);
        t.insert("apple", 1);
        t.decay(0.5);  // 1 * 0.5 = 0.5 -> 0, should drop
        assertEquals(List.of(), t.autocomplete("a"));
    }
}
