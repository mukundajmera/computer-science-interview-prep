import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

public class RankedStoreSelectorV2Test {
    private final RankedStoreSelector selector = new RankedStoreSelector();

    private static RankedStoreSelector.Workload w(String... needs) {
        RankedStoreSelector.Workload w = new RankedStoreSelector.Workload();
        for (String n : needs) {
            w.with(n);
        }
        return w;
    }

    private List<Integer> scores(RankedStoreSelector.Workload w) {
        Map<String, Integer> byStore = new HashMap<>();
        for (RankedStoreSelector.Ranking r : selector.rankStores(w)) {
            byStore.put(r.store, r.score);
        }
        List<Integer> out = new ArrayList<>();
        for (String s : RankedStoreSelector.STORES) {
            out.add(byStore.get(s));
        }
        return out;
    }

    private static List<String> stores(List<RankedStoreSelector.Ranking> ranked) {
        List<String> out = new ArrayList<>();
        for (RankedStoreSelector.Ranking r : ranked) {
            out.add(r.store + ":" + r.score);
        }
        return out;
    }

    @Test
    public void eachNeedScoresEveryStoreExactly() {
        assertEquals(Arrays.asList(3, 1, 0, -1, 1), scores(w("strong_transactions")));
        assertEquals(Arrays.asList(3, 0, -2, -2, 1), scores(w("join_heavy_queries")));
        assertEquals(Arrays.asList(-1, 3, 1, 0, 0), scores(w("flexible_schema")));
        assertEquals(Arrays.asList(-2, 2, 3, 3, -1), scores(w("massive_scale")));
        assertEquals(Arrays.asList(0, 0, -1, -1, 3), scores(w("graph_traversals")));
        assertEquals(Arrays.asList(0, 1, 3, 0, 0), scores(w("key_lookups_only")));
        assertEquals(Arrays.asList(-1, 0, 0, 3, -1), scores(w("time_series_writes")));
    }

    @Test
    public void storesOrderAndNoNeedsDefaultToRelational() {
        assertEquals(Arrays.asList("Relational", "Document", "KeyValue", "WideColumn", "Graph"),
                RankedStoreSelector.STORES);
        List<RankedStoreSelector.Ranking> ranked = selector.rankStores(w());
        assertEquals(Arrays.asList("Relational:0", "Document:0", "KeyValue:0", "WideColumn:0", "Graph:0"), stores(ranked));
        for (RankedStoreSelector.Ranking r : ranked) {
            assertTrue(r.reasons.isEmpty());
        }
        assertEquals("Relational", selector.chooseStore(w()));
    }

    @Test
    public void scoresAddUpAndRankBestFirst() {
        assertEquals(Arrays.asList("KeyValue:6", "Document:3", "WideColumn:3", "Graph:-1", "Relational:-2"),
                stores(selector.rankStores(w("massive_scale", "key_lookups_only"))));
        assertEquals(Arrays.asList("Graph:4", "Relational:3", "Document:1", "KeyValue:-1", "WideColumn:-2"),
                stores(selector.rankStores(w("strong_transactions", "graph_traversals"))));
    }

    @Test
    public void reasonsListEachActiveNeedInTableOrderWithSign() {
        RankedStoreSelector.Ranking rel = null;
        for (RankedStoreSelector.Ranking r : selector.rankStores(w("massive_scale", "strong_transactions"))) {
            if (r.store.equals("Relational")) {
                rel = r;
            }
        }
        assertEquals(Arrays.asList("strong_transactions: +3", "massive_scale: -2"), rel.reasons);
        assertEquals(1, rel.score);
        for (RankedStoreSelector.Ranking r : selector.rankStores(w("join_heavy_queries"))) {
            if (r.store.equals("KeyValue")) {
                assertEquals(Arrays.asList("join_heavy_queries: -2"), r.reasons);
            }
            if (r.store.equals("Graph")) {
                assertEquals(Arrays.asList("join_heavy_queries: +1"), r.reasons);
            }
        }
    }

    @Test
    public void chooseStoreMatchesTheV1Questions() {
        assertEquals("Relational", selector.chooseStore(w("strong_transactions")));
        assertEquals("Relational", selector.chooseStore(w("join_heavy_queries")));
        assertEquals("Document", selector.chooseStore(w("flexible_schema")));
        assertEquals("KeyValue", selector.chooseStore(w("massive_scale")));
        assertEquals("Graph", selector.chooseStore(w("graph_traversals")));
        assertEquals("WideColumn", selector.chooseStore(w("time_series_writes", "massive_scale")));
    }

    @Test
    public void validation() {
        Exception e = assertThrows(IllegalArgumentException.class, () -> selector.rankStores(null));
        assertEquals("workload must not be null", e.getMessage());
        e = assertThrows(IllegalArgumentException.class, () -> w("nope"));
        assertEquals("Unknown need 'nope'", e.getMessage());
    }

    @Test
    public void settingANeedTwiceCountsItOnce() {
        assertEquals(Arrays.asList(3, 1, 0, -1, 1), scores(w("strong_transactions", "strong_transactions")));
    }

    @Test
    public void zeroPointsAreShownWithAPlusSign() {
        for (RankedStoreSelector.Ranking r : selector.rankStores(w("key_lookups_only"))) {
            if (r.store.equals("Relational")) {
                assertEquals(Arrays.asList("key_lookups_only: +0"), r.reasons);
                assertEquals(0, r.score);
            }
        }
    }

    @Test
    public void withIsChainable() {
        RankedStoreSelector.Workload w = new RankedStoreSelector.Workload();
        assertSame(w, w.with("massive_scale"));
        assertEquals("KeyValue", selector.chooseStore(new RankedStoreSelector.Workload()
                .with("massive_scale").with("key_lookups_only")));
    }
}
