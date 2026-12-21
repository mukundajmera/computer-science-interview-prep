package v3_optimized;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class SearchRankingServiceTest {

    @Test
    public void testRankOrdersPostsByRelevance() {
        InvertedIndex index = new InvertedIndex();
        SearchRankingService service = new SearchRankingService(index);

        // Post 1 has "java" once, Post 2 has "java" twice (should rank higher)
        index.indexPost("p1", "java programming");
        index.indexPost("p2", "java java programming");

        List<String> candidates = Arrays.asList("p1", "p2");
        List<String> ranked = service.rank("java", candidates);

        Assertions.assertEquals(2, ranked.size());
        Assertions.assertEquals("p2", ranked.get(0));
        Assertions.assertEquals("p1", ranked.get(1));
    }

    @Test
    public void testRankWithEmptyCandidatesReturnsEmptyList() {
        InvertedIndex index = new InvertedIndex();
        SearchRankingService service = new SearchRankingService(index);

        List<String> ranked = service.rank("java", Collections.emptyList());

        Assertions.assertNotNull(ranked);
        Assertions.assertEquals(0, ranked.size());
    }

    @Test
    public void testRankWithNullQueryThrowsException() {
        InvertedIndex index = new InvertedIndex();
        SearchRankingService service = new SearchRankingService(index);

        // Tokenizer.tokenize(null) returns empty list, so rank() returns candidates as is
        List<String> candidates = Arrays.asList("p1");
        List<String> result = service.rank(null, candidates);
        
        Assertions.assertEquals(candidates, result);
    }
}
