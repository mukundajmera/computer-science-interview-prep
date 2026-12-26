import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;
import java.util.Arrays;

public class ShardedTrieManagerTest {

    @Test
    public void testBasicAutocomplete() {
        ShardedTrieManager manager = new ShardedTrieManager(3, 5);
        manager.insert("apple", 10);
        manager.insert("apricot", 20);
        
        List<String> results = manager.autocomplete("ap");
        
        Assertions.assertEquals(2, results.size());
        Assertions.assertEquals("apricot", results.get(0));
        Assertions.assertEquals("apple", results.get(1));
    }

    @Test
    public void testEdgeCases() {
        ShardedTrieManager manager = new ShardedTrieManager(3, 2);
        
        // Empty prefix
        manager.insert("apple", 10);
        List<String> emptyPrefixResults = manager.autocomplete("");
        Assertions.assertEquals(1, emptyPrefixResults.size());
        Assertions.assertEquals("apple", emptyPrefixResults.get(0));
        
        // No match
        List<String> noMatch = manager.autocomplete("z");
        Assertions.assertEquals(0, noMatch.size());
    }

    @Test
    public void testNullInsertThrowsException() {
        ShardedTrieManager manager = new ShardedTrieManager(3, 5);
        
        // The insert method calls word.toCharArray(), which throws NPE if word is null
        Assertions.assertThrows(NullPointerException.class, () -> {
            manager.insert(null, 10);
        });
    }
}
