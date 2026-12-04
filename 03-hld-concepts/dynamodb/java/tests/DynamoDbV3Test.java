import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import v3optimized.SimpleDynamoTable;
import v3optimized.SimpleDynamoTable.Item;

/** Tests for the v3 DynamoDB table model: conditional writes (inherited from v2) and the asynchronous GSI. */
public class DynamoDbV3Test {
    final SimpleDynamoTable t = new SimpleDynamoTable();

    static Map<String, Object> m(Object... kv) {
        Map<String, Object> map = new HashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            map.put((String) kv[i], kv[i + 1]);
        }
        return map;
    }

    static List<String> keys(List<Item> items) {
        List<String> out = new ArrayList<>();
        for (Item i : items) out.add(i.partitionKey + "/" + i.sortKey);
        return out;
    }

    static List<String> sortKeys(List<Item> items) {
        List<String> out = new ArrayList<>();
        for (Item i : items) out.add(i.sortKey);
        return out;
    }

    @Test
    public void putAndGetReturnTheExactItem() {
        t.putItem("chat-1", "0001", m("message", "hello"));
        Item item = t.getItem("chat-1", "0001");
        assertEquals("chat-1", item.partitionKey);
        assertEquals("0001", item.sortKey);
        assertEquals(m("message", "hello"), item.attributes);
        assertNull(t.getItem("chat-1", "0002"));
        assertNull(t.getItem("chat-2", "0001"));
    }

    @Test
    public void putCopiesTheAttributesAndOverwrites() {
        Map<String, Object> attrs = m("n", 1);
        t.putItem("p", "1", attrs);
        attrs.put("n", 99);
        assertEquals(1, t.getItem("p", "1").attributes.get("n"));
        t.putItem("p", "1", m("n", 2));
        assertEquals(m("n", 2), t.getItem("p", "1").attributes);
    }

    @Test
    public void deleteReportsWhetherSomethingWasRemoved() {
        t.putItem("p", "1", m());
        assertTrue(t.deleteItem("p", "1"));
        assertFalse(t.deleteItem("p", "1"));
        assertFalse(t.deleteItem("nope", "1"));
        assertNull(t.getItem("p", "1"));
    }

    @Test
    public void queryReturnsOnePartitionSortedBySortKey() {
        for (String sk : new String[] {"0003", "0001", "0002"}) t.putItem("chat-1", sk, m());
        t.putItem("chat-2", "0000", m());
        assertEquals(Arrays.asList("0001", "0002", "0003"), sortKeys(t.query("chat-1")));
        assertTrue(t.query("missing").isEmpty());
    }

    @Test
    public void rangeQueryIsInclusiveAtBothEnds() {
        for (String sk : new String[] {"0001", "0002", "0003", "0004"}) t.putItem("c", sk, m());
        assertEquals(Arrays.asList("0002", "0003"), sortKeys(t.queryRange("c", "0002", "0003")));
        assertEquals(Arrays.asList("0002"), sortKeys(t.queryRange("c", "0002", "0002")));
        assertTrue(t.queryRange("c", "0005", "0009").isEmpty());
    }

    @Test
    public void gsiQueryFiltersByAttributeAndSortsBySortAttribute() {
        t.defineGsi("by-user", "user", "ts");
        t.putItem("c1", "1", m("user", "u1", "ts", "b"));
        t.putItem("c2", "1", m("user", "u1", "ts", "a"));
        t.putItem("c2", "2", m("user", "u2", "ts", "c"));
        t.putItem("c3", "1", m("ts", "d"));
        t.applyGsiUpdates();
        assertEquals(Arrays.asList("c2/1", "c1/1"), keys(t.queryGsi("by-user", "u1")));
        assertEquals(Arrays.asList("c2/2"), keys(t.queryGsi("by-user", "u2")));
        assertTrue(t.queryGsi("by-user", "nobody").isEmpty());
        assertTrue(t.queryGsi("no-such-index", "u1").isEmpty());
    }

    @Test
    public void gsiWithoutASortAttributeReturnsEveryMatch() {
        t.defineGsi("by-user", "user", null);
        t.putItem("c1", "1", m("user", "u1"));
        t.putItem("c1", "2", m("user", "u1"));
        t.applyGsiUpdates();
        Set<String> got = new HashSet<>(keys(t.queryGsi("by-user", "u1")));
        assertEquals(new HashSet<>(Arrays.asList("c1/1", "c1/2")), got);
    }

    @Test
    public void gsiSortTreatsAMissingSortAttributeAsEmpty() {
        t.defineGsi("g", "user", "ts");
        t.putItem("c", "1", m("user", "u", "ts", "b"));
        t.putItem("c", "2", m("user", "u"));
        t.applyGsiUpdates();
        assertEquals(Arrays.asList("2", "1"), sortKeys(t.queryGsi("g", "u")));
    }

    @Test
    public void scanPagesInSortKeyOrder() {
        for (String sk : new String[] {"0003", "0001", "0002", "0004"}) t.putItem("p", sk, m());
        assertEquals(Arrays.asList("0001", "0002"), sortKeys(t.scan(2, 0)));
        assertEquals(Arrays.asList("0002", "0003"), sortKeys(t.scan(2, 1)));
        assertEquals(Arrays.asList("0004"), sortKeys(t.scan(5, 3)));
        assertTrue(t.scan(2, 10).isEmpty());
        assertTrue(t.scan(0, 0).isEmpty());
    }

    @Test
    public void putItemIfAbsentCreatesOnlyOnce() {
        assertTrue(t.putItemIf("p", "1", m("v", 1), null));
        assertFalse(t.putItemIf("p", "1", m("v", 2), null));
        assertEquals(m("v", 1), t.getItem("p", "1").attributes);
        assertTrue(t.putItemIf("p", "2", m("v", 3), null));
    }

    @Test
    public void putItemIfMatchesEveryExpectedAttribute() {
        t.putItem("p", "1", m("v", 1, "owner", "a"));
        assertFalse(t.putItemIf("p", "1", m("v", 2), m("v", 1, "owner", "b")));
        assertFalse(t.putItemIf("p", "1", m("v", 2), m("v", 9)));
        assertEquals(m("v", 1, "owner", "a"), t.getItem("p", "1").attributes);
        assertTrue(t.putItemIf("p", "1", m("v", 2, "owner", "a"), m("v", 1)));
        assertEquals(2, t.getItem("p", "1").attributes.get("v"));
        assertTrue(t.putItemIf("p", "1", m("v", 3, "owner", "a"), m("v", 2, "owner", "a")));
    }

    @Test
    public void putItemIfWithExpectedNeedsAnExistingItem() {
        assertFalse(t.putItemIf("p", "1", m("v", 1), m("v", 0)));
        assertFalse(t.putItemIf("p", "1", m("v", 1), m()));
        assertNull(t.getItem("p", "1"));
        t.putItem("p", "1", m("v", 0));
        assertTrue(t.putItemIf("p", "1", m("v", 1), m()));
    }

    @Test
    public void aMissingAttributeDoesNotMatchANullExpectation() {
        t.putItem("p", "1", m("v", 1));
        assertFalse(t.putItemIf("p", "1", m("v", 2), m("gone", null)));
        t.putItem("p", "2", m("gone", null));
        assertTrue(t.putItemIf("p", "2", m("v", 2), m("gone", null)));
    }

    @Test
    public void aFailedConditionalWriteLeavesTheItemUntouched() {
        t.putItem("p", "1", m("v", 1));
        Item before = t.getItem("p", "1");
        t.putItemIf("p", "1", m("v", 2), null);
        t.putItemIf("p", "1", m("v", 2), m("v", 5));
        assertSame(before, t.getItem("p", "1"));
    }

    @Test
    public void aSuccessfulConditionalWriteIsVisibleToTheIndex() {
        t.defineGsi("g", "user", null);
        assertTrue(t.putItemIf("p", "1", m("user", "u"), null));
        t.applyGsiUpdates();
        assertEquals(Arrays.asList("p/1"), keys(t.queryGsi("g", "u")));
        assertTrue(t.putItemIf("p", "1", m("user", "w"), m("user", "u")));
        t.applyGsiUpdates();
        assertTrue(t.queryGsi("g", "u").isEmpty());
        assertEquals(Arrays.asList("p/1"), keys(t.queryGsi("g", "w")));
    }

    List<String> users(String name) {
        return keys(t.queryGsi("g", name));
    }

    @Test
    public void aWriteIsNotVisibleInTheIndexUntilApplied() {
        t.defineGsi("g", "user", "ts");
        t.putItem("p", "1", m("user", "u", "ts", "1"));
        assertEquals("u", t.getItem("p", "1").attributes.get("user"));
        assertTrue(users("u").isEmpty());
        assertEquals(1, t.pendingGsiUpdates());
        assertEquals(1, t.applyGsiUpdates());
        assertEquals(Arrays.asList("p/1"), users("u"));
        assertEquals(0, t.pendingGsiUpdates());
    }

    @Test
    public void updatesApplyOldestFirstAndInSteps() {
        t.defineGsi("g", "user", "ts");
        t.putItem("p", "1", m("user", "u", "ts", "1"));
        t.putItem("p", "2", m("user", "u", "ts", "2"));
        t.putItem("p", "3", m("user", "u", "ts", "3"));
        assertEquals(1, t.applyGsiUpdates(1));
        assertEquals(Arrays.asList("p/1"), users("u"));
        assertEquals(2, t.applyGsiUpdates(5));
        assertEquals(Arrays.asList("p/1", "p/2", "p/3"), users("u"));
        assertEquals(0, t.applyGsiUpdates());
        assertEquals(0, t.applyGsiUpdates(0));
    }

    @Test
    public void theIndexServesTheOldVersionUntilTheUpdateIsApplied() {
        t.defineGsi("g", "user", "ts");
        t.putItem("p", "1", m("user", "u", "ts", "1"));
        t.applyGsiUpdates();
        t.putItem("p", "1", m("user", "w", "ts", "2"));
        assertEquals(Arrays.asList("p/1"), users("u"));
        assertTrue(users("w").isEmpty());
        t.applyGsiUpdates();
        assertTrue(users("u").isEmpty());
        assertEquals(Arrays.asList("p/1"), users("w"));
    }

    @Test
    public void aDeleteLeavesAStaleIndexEntryUntilApplied() {
        t.defineGsi("g", "user", "ts");
        t.putItem("p", "1", m("user", "u", "ts", "1"));
        t.applyGsiUpdates();
        assertTrue(t.deleteItem("p", "1"));
        assertEquals(Arrays.asList("p/1"), users("u"));
        assertEquals(1, t.pendingGsiUpdates());
        t.applyGsiUpdates();
        assertTrue(users("u").isEmpty());
    }

    @Test
    public void aDeleteOfAMissingItemQueuesNothing() {
        t.defineGsi("g", "user", "ts");
        assertFalse(t.deleteItem("p", "1"));
        assertEquals(0, t.pendingGsiUpdates());
    }

    @Test
    public void aFailedConditionalWriteQueuesNothing() {
        t.defineGsi("g", "user", "ts");
        t.putItem("p", "1", m("user", "u", "ts", "1"));
        t.applyGsiUpdates();
        assertFalse(t.putItemIf("p", "1", m("user", "w", "ts", "2"), null));
        assertEquals(0, t.pendingGsiUpdates());
    }

    @Test
    public void putThenDeleteAppliedInOrderLeavesTheIndexEmpty() {
        t.defineGsi("g", "user", "ts");
        t.putItem("p", "1", m("user", "u", "ts", "1"));
        t.deleteItem("p", "1");
        assertEquals(2, t.applyGsiUpdates());
        assertTrue(users("u").isEmpty());
    }

    @Test
    public void theSameSortKeyUnderDifferentPartitionsStaysSeparate() {
        t.defineGsi("g", "user", "ts");
        t.putItem("a", "1", m("user", "u", "ts", "1"));
        t.putItem("b", "1", m("user", "u", "ts", "2"));
        t.applyGsiUpdates();
        t.deleteItem("a", "1");
        t.applyGsiUpdates();
        assertEquals(Arrays.asList("b/1"), users("u"));
    }

    @Test
    public void partitionAndSortKeysThatConcatenateAlikeStaySeparate() {
        t.defineGsi("g", "user", "ts");
        t.putItem("ab", "c", m("user", "u", "ts", "1"));
        t.putItem("a", "bc", m("user", "u", "ts", "2"));
        t.applyGsiUpdates();
        t.deleteItem("a", "bc");
        t.applyGsiUpdates();
        assertEquals(Arrays.asList("ab/c"), users("u"));
    }

    @Test
    public void aGsiDefinedLateStartsWithTheExistingItems() {
        t.putItem("p", "1", m("user", "u"));
        t.defineGsi("g", "user", null);
        assertEquals(Arrays.asList("p/1"), users("u"));
        assertEquals(1, t.pendingGsiUpdates());
    }

    @Test
    public void baseTableReadsAreNeverStale() {
        t.defineGsi("g", "user", "ts");
        t.putItem("p", "1", m("user", "u", "ts", "1"));
        assertEquals(1, t.query("p").size());
        assertEquals(1, t.scan(5, 0).size());
        assertEquals(1, t.queryRange("p", "0", "9").size());
    }

    @Test
    public void sortAttributeComparesAsText() {
        // Pinned as current behavior: the sort attribute is compared as a string, so 10 sorts before 9.
        t.defineGsi("g", "u", "n");
        t.putItem("p", "1", m("u", "a", "n", 9));
        t.putItem("p", "2", m("u", "a", "n", 10));
        t.applyGsiUpdates();
        assertEquals(Arrays.asList("p/2", "p/1"), keys(t.queryGsi("g", "a")));
    }

    @Test
    public void definingASecondIndexLeavesTheFirstIndexUnchanged() {
        t.defineGsi("byc", "c", null);
        t.putItem("p", "1", m("c", "x"));
        t.applyGsiUpdates();
        t.putItem("p", "1", m("c", "y"));
        t.defineGsi("byd", "d", null);
        assertEquals(Arrays.asList("p/1"), keys(t.queryGsi("byc", "x")));
        assertTrue(t.queryGsi("byc", "y").isEmpty());
        assertEquals(1, t.pendingGsiUpdates());
    }

    @Test
    public void aNewIndexStartsFromTheBaseTable() {
        t.putItem("p", "1", m("c", "y"));
        t.defineGsi("byc", "c", null);
        assertEquals(Arrays.asList("p/1"), keys(t.queryGsi("byc", "y")));
    }

    @Test
    public void redefiningAnIndexRebuildsItFromTheBaseTable() {
        t.defineGsi("g", "c", null);
        t.putItem("p", "1", m("c", "x", "d", "z"));
        t.applyGsiUpdates();
        t.defineGsi("g", "d", null);
        assertTrue(t.queryGsi("g", "x").isEmpty());
        assertEquals(Arrays.asList("p/1"), keys(t.queryGsi("g", "z")));
    }

    @Test
    public void everyIndexReceivesAppliedUpdates() {
        t.defineGsi("byc", "c", null);
        t.defineGsi("byd", "d", null);
        t.putItem("p", "1", m("c", "x", "d", "z"));
        t.applyGsiUpdates();
        assertEquals(1, t.queryGsi("byc", "x").size());
        assertEquals(1, t.queryGsi("byd", "z").size());
        t.deleteItem("p", "1");
        t.applyGsiUpdates();
        assertTrue(t.queryGsi("byc", "x").isEmpty());
        assertTrue(t.queryGsi("byd", "z").isEmpty());
    }

    @Test
    public void eachIndexReadsItsOwnStore() {
        t.defineGsi("byc", "c", null);
        t.putItem("p", "1", m("c", "x", "d", "z"));
        t.defineGsi("byd", "d", null);
        assertEquals(Arrays.asList("p/1"), keys(t.queryGsi("byd", "z")));
        assertTrue(t.queryGsi("byc", "x").isEmpty());
    }

    @Test
    public void redefiningAnIndexPicksUpPendingWritesFromTheBaseTable() {
        t.defineGsi("g", "c", null);
        t.putItem("p", "1", m("c", "x"));
        t.defineGsi("g", "c", null);
        assertEquals(Arrays.asList("p/1"), keys(t.queryGsi("g", "x")));
    }
}
