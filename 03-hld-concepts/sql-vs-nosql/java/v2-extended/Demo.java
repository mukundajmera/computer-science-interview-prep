public class Demo {
    public static void main(String[] args) {
        RankedStoreSelector selector = new RankedStoreSelector();
        RankedStoreSelector.Workload w = new RankedStoreSelector.Workload()
                .with("massive_scale").with("key_lookups_only");
        for (RankedStoreSelector.Ranking r : selector.rankStores(w)) {
            System.out.println(r.store + " " + r.score + " " + r.reasons);
        }
    }
}
