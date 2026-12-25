import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class SkipListSortedSetV2Test {

    @Test
    public void testUpdateAndRetrieveTopK() {
        SkipListSortedSetV2 set = new SkipListSortedSetV2();
        set.updateScore("player1", 100, 1000L);
        set.updateScore("player2", 200, 2000L);
        
        List<SkipListSortedSetV2.Entry> top = set.getTopK(1);
        Assertions.assertEquals(1, top.size());
        Assertions.assertEquals("player2", top.get(0).userId);
        Assertions.assertEquals(200, top.get(0).score);
    }

    @Test
    public void testEmptySetReturnsNoRank() {
        SkipListSortedSetV2 set = new SkipListSortedSetV2();
        int rank = set.getRank("nonexistent");
        Assertions.assertEquals(-1, rank);
        Assertions.assertEquals(0, set.size());
    }

    @Test
    public void testRemoveUserUpdatesSizeAndRank() {
        SkipListSortedSetV2 set = new SkipListSortedSetV2();
        set.updateScore("p1", 50, 100L);
        set.updateScore("p2", 60, 200L);
        
        Assertions.assertEquals(2, set.size());
        set.removeUser("p1");
        
        Assertions.assertEquals(1, set.size());
        Assertions.assertEquals(-1, set.getRank("p1"));
        Assertions.assertEquals(1, set.getRank("p2"));
    }
}
