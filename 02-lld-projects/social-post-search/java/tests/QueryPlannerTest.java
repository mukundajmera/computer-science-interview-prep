package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class QueryPlannerTest {

    @Test
    public void testPlanAndExecuteNormalCase() {
        InvertedIndex index = new InvertedIndex();
        index.indexPost("p1", "java programming");
        index.indexPost("p2", "java development");
        QueryPlanner planner = new QueryPlanner(index);

        List<String> results = planner.planAndExecute("java");
        
        Assertions.assertEquals(2, results.size());
        Assertions.assertTrue(results.contains("p1"));
        Assertions.assertTrue(results.contains("p2"));
    }

    @Test
    public void testPlanAndExecuteEmptyInput() {
        InvertedIndex index = new InvertedIndex();
        QueryPlanner planner = new QueryPlanner(index);

        List<String> results = planner.planAndExecute("");
        Assertions.assertEquals(0, results.size());

        List<String> nullResults = planner.planAndExecute(null);
        Assertions.assertEquals(0, nullResults.size());
    }

    @Test
    public void testPlanAndExecuteRejectsInvalidTokens() {
        InvertedIndex index = new InvertedIndex();
        index.indexPost("p1", "hello");
        QueryPlanner planner = new QueryPlanner(index);

        // "OR" and "AND" are stop words in Tokenizer, so they are ignored.
        // Querying "OR" should result in an empty list because no valid terms are found.
        List<String> results = planner.planAndExecute("OR AND");
        
        Assertions.assertNotNull(results);
        Assertions.assertEquals(0, results.size());
    }
}
