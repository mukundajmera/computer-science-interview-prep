import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

/** Mirrors python/tests/test_v3.py: same cases and expected values. */
public class ShardedTrieManagerV3Test {

    @Test
    public void testShardingDistribution() {
        ShardedTrieManager manager = new ShardedTrieManager(3, 10);
        manager.insert("apple", 10);  // shard 0 (a-i)
        manager.insert("mango", 20);  // shard 1 (j-r)
        manager.insert("zebra", 5);   // shard 2 (s-z)
        assertEquals(List.of("apple"), manager.autocomplete("a"));
        assertEquals(List.of("mango"), manager.autocomplete("m"));
        assertEquals(List.of("zebra"), manager.autocomplete("z"));
    }

    @Test
    public void testSnapshotSwap() {
        ShardedTrieManager manager = new ShardedTrieManager(3, 10);
        manager.insert("apple", 10);
        assertEquals(List.of("apple"), manager.autocomplete("a"));

        manager.buildSnapshot(List.of(new WordFreq("apricot", 20), new WordFreq("app", 15)));
        assertEquals(List.of("apple"), manager.autocomplete("a"));  // before swap, still old data

        manager.swapSnapshot();
        assertEquals(List.of("apricot", "app"), manager.autocomplete("a"));  // after swap, new data
    }

    @Test
    public void testEmptyPrefix() {
        ShardedTrieManager manager = new ShardedTrieManager(3, 10);
        manager.insert("apple", 10);
        manager.insert("mango", 20);  // different shard; empty prefix hashes to shard 0
        assertEquals(List.of("apple"), manager.autocomplete(""));
    }

    @Test
    public void testNoMatch() {
        ShardedTrieManager manager = new ShardedTrieManager(3, 10);
        manager.insert("apple", 10);
        assertEquals(List.of(), manager.autocomplete("b"));
    }

    @Test
    public void testLimit() {
        ShardedTrieManager manager = new ShardedTrieManager(3, 2);
        manager.insert("apple", 10);
        manager.insert("app", 20);
        manager.insert("apricot", 30);
        assertEquals(List.of("apricot", "app"), manager.autocomplete("ap"));
    }

    @Test
    public void testBuildSnapshotMultiple() {
        ShardedTrieManager manager = new ShardedTrieManager(3, 10);
        manager.buildSnapshot(List.of(
                new WordFreq("apple", 10), new WordFreq("mango", 20),
                new WordFreq("zebra", 30), new WordFreq("app", 5)));
        manager.swapSnapshot();
        assertEquals(List.of("apple", "app"), manager.autocomplete("a"));
        assertEquals(List.of("mango"), manager.autocomplete("m"));
        assertEquals(List.of("zebra"), manager.autocomplete("z"));
    }
}
