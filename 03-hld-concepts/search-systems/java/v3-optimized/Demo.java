import java.util.List;

public class Demo {
    public static void main(String[] args) {
        ShardedSearch engine = new ShardedSearch(3);
        String[] docs = {
            "The quick brown fox jumps over the lazy dog.",
            "Fast foxes run quickly.",
            "Quick brown dogs.",
            "A lazy afternoon.",
            "Brown bread and quick soup."
        };
        for (int i = 0; i < docs.length; i++) {
            engine.addDocument(i + 1, docs[i]);
        }
        for (int shard = 0; shard < 3; shard++) {
            System.out.println("Shard " + shard + " holds docs " + engine.shardDocIds(shard));
        }
        System.out.println("\nTop 2 for 'quick brown':");
        List<ShardedSearch.SearchResult> results = engine.search("quick brown", "OR", 2);
        for (ShardedSearch.SearchResult result : results) {
            System.out.println("Doc " + result.docId + ", Score: " + result.score);
        }
    }
}
