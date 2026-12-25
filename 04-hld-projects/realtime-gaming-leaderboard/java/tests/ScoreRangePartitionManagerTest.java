import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class ScoreRangePartitionManagerTest {

    @Test
    public void testUpdateAndRetrieveScore() {
        ScoreRangePartitionManager manager = new ScoreRangePartitionManager(100);
        manager.updateScore("player1", 50, 1000L);
        
        Assertions.assertEquals(50, manager.getScore("player1"));
        List<SkipListSortedSet.Entry> top = manager.getTopK(1);
        Assertions.assertEquals(1, top.size());
        Assertions.assertEquals("player1", top.get(0).userId);
    }

    @Test
    public void testEmptyManagerReturnsEmptyResults() {
        ScoreRangePartitionManager manager = new ScoreRangePartitionManager(100);
        
        Assertions.assertEquals(-1, manager.getRank("nonexistent"));
        Assertions.assertEquals(0, manager.getTopK(10).size());
        Assertions.assertEquals(0, manager.getRelativeWindow("nonexistent", 5).size());
    }

    @Test
    public void testGetRankForNonExistentUserReturnsNegativeOne() {
        ScoreRangePartitionManager manager = new ScoreRangePartitionManager(100);
        manager.updateScore("player1", 10, 1000L);
        
        // The class returns -1 if the user is not found in the map
        int rank = manager.getRank("unknownUser");
        Assertions.assertEquals(-1, rank);
    }
}
