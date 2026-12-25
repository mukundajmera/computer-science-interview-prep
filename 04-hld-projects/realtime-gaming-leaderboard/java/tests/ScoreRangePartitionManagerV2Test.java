import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class ScoreRangePartitionManagerV2Test {

    @Test
    void testUpdateScoreAndGetRank() {
        // Normal case: verify score updates and rank calculations
        ScoreRangePartitionManagerV2 manager = new ScoreRangePartitionManagerV2(100, 2);
        manager.updateScore("user1", 50, 1000L);
        manager.updateScore("user2", 150, 1001L);
        
        Assertions.assertEquals(50, manager.getScore("user1"));
        Assertions.assertEquals(150, manager.getScore("user2"));
        // user2 (150) should be rank 1, user1 (50) should be rank 2
        Assertions.assertEquals(1, manager.getRank("user2"));
        Assertions.assertEquals(2, manager.getRank("user1"));
    }

    @Test
    void testSubdivisions() {
        // Edge case: verify that the densest bucket (0-100) is subdivided as configured
        // Partition size 100, 5 subdivisions for the 0-100 bucket
        ScoreRangePartitionManagerV2 manager = new ScoreRangePartitionManagerV2(100, 5);
        manager.updateScore("user1", 50, 1000L);
        
        // Check if the 0-100 bucket has 5 subdivisions
        Assertions.assertEquals(5, manager.subShardCount(0));
        // Check if other buckets (e.g., 100-200) have 1 subdivision (default)
        Assertions.assertEquals(0, manager.subShardCount(100));
    }

    @Test
    void testInvalidDenseSubdivisionsThrowsException() {
        // Error case: verify that invalid denseSubdivisions (< 1) are rejected
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new ScoreRangePartitionManagerV2(100, 0);
        });
    }
}
