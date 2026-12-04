import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import v2extended.SimpleDynamoTable;
import v2extended.SimpleDynamoTable.Item;

/** Tests for the v2 DynamoDB table model: conditional writes. */
public class DynamoDbV2Test {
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
        Set<String> got = new HashSet<>(keys(t.queryGsi("by-user", "u1")));
        assertEquals(new HashSet<>(Arrays.asList("c1/1", "c1/2")), got);
    }

    @Test
    public void gsiSortTreatsAMissingSortAttributeAsEmpty() {
        t.defineGsi("g", "user", "ts");
        t.putItem("c", "1", m("user", "u", "ts", "b"));
        t.putItem("c", "2", m("user", "u"));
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
        assertEquals(Arrays.asList("p/1"), keys(t.queryGsi("g", "u")));
        assertTrue(t.putItemIf("p", "1", m("user", "w"), m("user", "u")));
        assertTrue(t.queryGsi("g", "u").isEmpty());
        assertEquals(Arrays.asList("p/1"), keys(t.queryGsi("g", "w")));
    }

    @Test
    public void sortAttributeComparesAsText() {
        // Pinned as current behavior: the sort attribute is compared as a string, so 10 sorts before 9.
        t.defineGsi("g", "u", "n");
        t.putItem("p", "1", m("u", "a", "n", 9));
        t.putItem("p", "2", m("u", "a", "n", 10));
        assertEquals(Arrays.asList("p/2", "p/1"), keys(t.queryGsi("g", "a")));
    }
}
