import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class SkipListSortedSetTest {

    @Test
    public void testUpdateAndRetrieveTopK() {
        SkipListSortedSet set = new SkipListSortedSet();
        set.updateScore("player1", 100, 1000L);
        set.updateScore("player2", 200, 2000L);
        
        List<SkipListSortedSet.Entry> top = set.getTopK(1);
        Assertions.assertEquals(1, top.size());
        Assertions.assertEquals("player2", top.get(0).userId);
        Assertions.assertEquals(200, top.get(0).score);
    }

    @Test
    public void testEmptySetReturnsEmptyListAndNegativeRank() {
        SkipListSortedSet set = new SkipListSortedSet();
        
        List<SkipListSortedSet.Entry> top = set.getTopK(5);
        Assertions.assertEquals(0, top.size());
        
        int rank = set.getRank("nonexistent");
        Assertions.assertEquals(-1, rank);
        
        Assertions.assertEquals(0, set.size());
    }

    @Test
    public void testGetRankForNonExistentUserReturnsNegativeOne() {
        SkipListSortedSet set = new SkipListSortedSet();
        set.updateScore("player1", 50, 1000L);
        
        int rank = set.getRank("player2");
        Assertions.assertEquals(-1, rank);
        
        Integer score = set.getScore("player2");
        Assertions.assertNull(score);
    }
}
