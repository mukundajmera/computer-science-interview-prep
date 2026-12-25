import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.HashSet;

public class PrefixShardRouterV2Test {

    @Test
    public void testShardIndexRoutingNormalCases() {
        PrefixShardRouterV2 router = new PrefixShardRouterV2(new HashSet<>());
        
        // 'a' is the first boundary, index 0
        Assertions.assertEquals(0, router.shardIndex("apple"));
        // 'd' is the second boundary, index 1
        Assertions.assertEquals(1, router.shardIndex("dog"));
        // 'z' is in the last range
        Assertions.assertEquals(8, router.shardIndex("zebra"));
    }

    @Test
    public void testShardIndexEdgeCases() {
        PrefixShardRouterV2 router = new PrefixShardRouterV2(new HashSet<>());
        
        // Null or empty prefix returns -1
        Assertions.assertEquals(-1, router.shardIndex(null));
        Assertions.assertEquals(-1, router.shardIndex(""));
        
        // Non-letter prefix lands on catch-all (last index)
        // Default boundaries length is 9, so last index is 8
        Assertions.assertEquals(8, router.shardIndex("123"));
        Assertions.assertEquals(8, router.shardIndex("!@#"));
    }

    @Test
    public void testShardCountMatchesBoundaries() {
        char[] customBoundaries = {'a', 'm'};
        PrefixShardRouterV2 router = new PrefixShardRouterV2(customBoundaries, new HashSet<>());
        
        // Should have exactly as many shards as boundaries
        Assertions.assertEquals(2, router.shardCount());
        
        // Verify index logic for custom boundaries
        // 'a' to 'l' -> index 0
        // 'm' to 'z' -> index 1
        Assertions.assertEquals(0, router.shardIndex("apple"));
        Assertions.assertEquals(1, router.shardIndex("monkey"));
    }
}
