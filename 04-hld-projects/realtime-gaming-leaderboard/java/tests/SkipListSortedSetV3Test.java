import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class SkipListSortedSetV3Test {

    @Test
    public void testUpdateAndRetrieveEntry() {
        SkipListSortedSetV3 set = new SkipListSortedSetV3();
        set.updateScore("user1", 100, 1000L);
        
        Assertions.assertEquals(1, set.size(), "Set should contain one user");
        Assertions.assertEquals(1, set.getRank("user1"), "User should be ranked 1");
    }

    @Test
    public void testEmptySetBehavior() {
        SkipListSortedSetV3 set = new SkipListSortedSetV3();
        
        Assertions.assertEquals(0, set.size(), "New set should be empty");
        Assertions.assertEquals(-1, set.getRank("nonexistent"), "Rank of missing user should be -1");
    }

    @Test
    public void testEntryComparisonLogic() {
        SkipListSortedSetV3.Entry e1 = new SkipListSortedSetV3.Entry("a", 100, 10L);
        SkipListSortedSetV3.Entry e2 = new SkipListSortedSetV3.Entry("b", 200, 10L);
        
        // compareTo returns negative if this > other (higher score first)
        // e2 (200) should be "less than" e1 (100) in terms of rank order
        Assertions.assertTrue(e2.compareTo(e1) < 0, "Higher score should come before lower score");
        
        SkipListSortedSetV3.Entry e3 = new SkipListSortedSetV3.Entry("a", 100, 10L);
        Assertions.assertEquals(e1, e3, "Entries with same fields should be equal");
    }
}
