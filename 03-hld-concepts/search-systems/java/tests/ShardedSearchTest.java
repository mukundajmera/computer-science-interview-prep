import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class ShardedSearchTest {

    @Test
    void testNormalSearch() {
        ShardedSearch engine = new ShardedSearch(2);
        engine.addDocument(1, "apple banana");
        engine.addDocument(2, "apple");
        
        // Search for "apple" with OR operator, top 2 results
        List<ShardedSearch.SearchResult> results = engine.search("apple", "OR", 2);
        
        // Should find both documents
        Assertions.assertEquals(2, results.size());
        
        // Doc 2 ("apple") should have a higher score than Doc 1 ("apple banana")
        // because Doc 2 is shorter (length 1 vs 2).
        Assertions.assertEquals(2, results.get(0).docId);
        Assertions.assertEquals(1, results.get(1).docId);
    }

    @Test
    void testEmptyQueryReturnsNoResults() {
        ShardedSearch engine = new ShardedSearch(1);
        engine.addDocument(1, "content");
        
        List<ShardedSearch.SearchResult> results = engine.search("", "OR", 1);
        
        Assertions.assertEquals(0, results.size());
    }

    @Test
    void testInvalidInputs() {
        // Constructor rejects numShards < 1
        Assertions.assertThrows(IllegalArgumentException.class, () -> new ShardedSearch(0));
        
        // Search rejects topK < 1
        ShardedSearch engine = new ShardedSearch(1);
        Assertions.assertThrows(IllegalArgumentException.class, () -> engine.search("query", "OR", 0));
    }
}
