import java.util.*;

/** Scores five storage families against a workload and explains the ranking. */
public class RankedStoreSelector {
    public static final List<String> STORES =
            Collections.unmodifiableList(Arrays.asList("Relational", "Document", "KeyValue", "WideColumn", "Graph"));

    /** Points per store, in STORES order, added when the need is set. */
    private static final Object[][] NEEDS = {
        {"strong_transactions", new int[] {3, 1, 0, -1, 1}},
        {"join_heavy_queries", new int[] {3, 0, -2, -2, 1}},
        {"flexible_schema", new int[] {-1, 3, 1, 0, 0}},
        {"massive_scale", new int[] {-2, 2, 3, 3, -1}},
        {"graph_traversals", new int[] {0, 0, -1, -1, 3}},
        {"key_lookups_only", new int[] {0, 1, 3, 0, 0}},
        {"time_series_writes", new int[] {-1, 0, 0, 3, -1}},
    };

    public static final class Workload {
        private final Set<String> needs = new HashSet<>();

        public Workload with(String need) {
            boolean known = false;
            for (Object[] n : NEEDS) {
                known |= n[0].equals(need);
            }
            if (!known) {
                throw new IllegalArgumentException("Unknown need '" + need + "'");
            }
            needs.add(need);
            return this;
        }

        boolean has(String need) {
            return needs.contains(need);
        }
    }

    public static final class Ranking {
        public final String store;
        public final int score;
        public final List<String> reasons;

        Ranking(String store, int score, List<String> reasons) {
            this.store = store;
            this.score = score;
            this.reasons = reasons;
        }
    }

    /** Best first. Ties keep the STORES order, so a workload with no needs picks Relational. */
    public List<Ranking> rankStores(Workload workload) {
        if (workload == null) {
            throw new IllegalArgumentException("workload must not be null");
        }
        List<Ranking> ranked = new ArrayList<>();
        for (int i = 0; i < STORES.size(); i++) {
            int score = 0;
            List<String> reasons = new ArrayList<>();
            for (Object[] n : NEEDS) {
                if (workload.has((String) n[0])) {
                    int points = ((int[]) n[1])[i];
                    score += points;
                    reasons.add(n[0] + ": " + (points >= 0 ? "+" : "") + points);
                }
            }
            ranked.add(new Ranking(STORES.get(i), score, reasons));
        }
        ranked.sort((a, b) -> Integer.compare(b.score, a.score)); // stable sort keeps STORES order on ties
        return ranked;
    }

    public String chooseStore(Workload workload) {
        return rankStores(workload).get(0).store;
    }
}
