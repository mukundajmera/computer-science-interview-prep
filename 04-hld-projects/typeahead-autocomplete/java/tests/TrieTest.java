import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.Arrays;
import java.util.List;

public class TrieTest {

    @Test
    public void testAutocompleteNormalCase() {
        Trie trie = new Trie(2);
        trie.insert("apple", 10);
        trie.insert("app", 20);
        trie.insert("apricot", 5);
        
        List<String> results = trie.autocomplete("ap");
        
        Assertions.assertEquals(2, results.size());
        Assertions.assertEquals("app", results.get(0));
        Assertions.assertEquals("apple", results.get(1));
    }

    @Test
    public void testAutocompleteEmptyPrefixAndNoMatch() {
        Trie trie = new Trie(5);
        trie.insert("apple", 10);
        
        // Test non-existent prefix
        List<String> noMatch = trie.autocomplete("z");
        Assertions.assertTrue(noMatch.isEmpty());
        
        // Test empty string prefix (should return everything in root)
        List<String> emptyPrefix = trie.autocomplete("");
        Assertions.assertEquals(1, emptyPrefix.size());
        Assertions.assertEquals("apple", emptyPrefix.get(0));
    }

    @Test
    public void testDecayRejectionOrRemoval() {
        Trie trie = new Trie(2);
        trie.insert("apple", 1);
        
        // Decay to 0 frequency
        trie.decay(0.1);
        
        List<String> results = trie.autocomplete("a");
        Assertions.assertEquals(0, results.size(), "Word should be removed after decay to 0");
        
        // Verify that calling decay on an empty trie does not throw an exception
        Trie emptyTrie = new Trie(1);
        Assertions.assertDoesNotThrow(() -> emptyTrie.decay(0.5));
    }
}
