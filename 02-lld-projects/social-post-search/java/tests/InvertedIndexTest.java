package v3_optimized;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import java.util.List;

public class InvertedIndexTest {

    @Test
    public void testIndexAndSearchNormalCase() {
        InvertedIndex index = new InvertedIndex();
        index.indexPost("p1", "hello world");
        index.indexPost("p2", "hello java");

        List<String> results = index.searchTerm("hello", 10);
        
        Assertions.assertEquals(2, results.size());
        Assertions.assertTrue(results.contains("p1"));
        Assertions.assertTrue(results.contains("p2"));
    }

    @Test
    public void testSearchWithEmptyIndexReturnsEmptyList() {
        InvertedIndex index = new InvertedIndex();
        
        List<String> results = index.searchTerm("nonexistent", 5);
        
        Assertions.assertNotNull(results);
        Assertions.assertEquals(0, results.size());
    }

    @Test
    public void testDeletePostRemovesFromIndex() {
        InvertedIndex index = new InvertedIndex();
        index.indexPost("p1", "java");
        
        Assertions.assertEquals(1, index.getTotalDocs());
        
        index.deletePost("p1");
        
        Assertions.assertEquals(0, index.getTotalDocs());
        Assertions.assertEquals(0, index.searchTerm("java", 10).size());
    }
}
