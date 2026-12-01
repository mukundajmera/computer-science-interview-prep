import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

/** Mirrors python/tests/test_v1.py: same cases and expected values. */
public class TrieV1Test {

    @Test
    public void testInsertAndAutocomplete() {
        Trie t = new Trie();
        t.insert("apple");
        t.insert("app");
        t.insert("apricot");
        t.insert("banana");
        assertEquals(List.of("app", "apple", "apricot"), t.autocomplete("ap"));
    }

    @Test
    public void testNoMatch() {
        Trie t = new Trie();
        t.insert("apple");
        assertEquals(List.of(), t.autocomplete("b"));
    }

    @Test
    public void testExactMatch() {
        Trie t = new Trie();
        t.insert("apple");
        assertEquals(List.of("apple"), t.autocomplete("apple"));
    }

    @Test
    public void testLimit() {
        Trie t = new Trie();
        for (int i = 0; i < 15; i++) {
            t.insert(String.format("app%02d", i));
        }
        assertEquals(10, t.autocomplete("app").size());
    }

    @Test
    public void testEmptyPrefix() {
        Trie t = new Trie();
        t.insert("a");
        t.insert("b");
        assertEquals(List.of("a", "b"), t.autocomplete(""));
    }

    @Test
    public void testCaseSensitive() {
        Trie t = new Trie();
        t.insert("Apple");
        t.insert("apple");
        assertEquals(List.of("Apple"), t.autocomplete("A"));
    }
}
