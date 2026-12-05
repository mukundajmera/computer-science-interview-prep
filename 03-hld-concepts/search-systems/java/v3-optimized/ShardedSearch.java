import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Inverted index search, v3: documents are spread over several shards and a query
 * is answered by scatter-gather.
 *
 * THEORY.md describes the path: hash the doc ID to pick a shard, send the query to
 * every shard, let each shard return its top results, merge them. Per-shard idf
 * would rank the same document differently depending on its shard, so the
 * coordinator first collects each term's document frequency from every shard (a
 * "DFS" round) and scores with global numbers. The result for any shard count
 * equals the result for one shard.
 */
public class ShardedSearch {

    public static class SearchResult {
        public final int docId;
        public final double score;

        public SearchResult(int docId, double score) {
            this.docId = docId;
            this.score = score;
        }
    }

    /** One shard: a local inverted index. It never sees documents of other shards. */
    static class Shard {
        final Map<String, Map<Integer, Integer>> index = new HashMap<>();
        final Map<Integer, Integer> docLengths = new HashMap<>();

        void add(int docId, List<String> tokens) {
            if (docLengths.containsKey(docId)) {
                remove(docId);
            }
            docLengths.put(docId, tokens.size());
            for (String token : tokens) {
                index.computeIfAbsent(token, t -> new HashMap<>()).merge(docId, 1, Integer::sum);
            }
        }

        private void remove(int docId) {
            docLengths.remove(docId);
            List<String> empty = new ArrayList<>();
            for (Map.Entry<String, Map<Integer, Integer>> e : index.entrySet()) {
                e.getValue().remove(docId);
                if (e.getValue().isEmpty()) {
                    empty.add(e.getKey());
                }
            }
            for (String term : empty) {
                index.remove(term);
            }
        }

        int docFreq(String term) {
            Map<Integer, Integer> postings = index.get(term);
            return postings == null ? 0 : postings.size();
        }

        List<SearchResult> topK(List<String> terms, String operator, Map<String, Double> idf, int k) {
            Set<Integer> matching = new HashSet<>();
            boolean first = true;
            for (String term : terms) {
                Map<Integer, Integer> postings = index.get(term);
                Set<Integer> ids = postings == null ? new HashSet<Integer>() : postings.keySet();
                if ("AND".equalsIgnoreCase(operator)) {
                    if (first) {
                        matching.addAll(ids);
                    } else {
                        matching.retainAll(ids);
                    }
                } else {
                    matching.addAll(ids);
                }
                first = false;
            }
            List<SearchResult> scored = new ArrayList<>();
            for (int docId : matching) {
                double length = docLengths.get(docId);
                double score = 0.0;
                for (String term : terms) {
                    Map<Integer, Integer> postings = index.get(term);
                    int count = postings == null ? 0 : postings.getOrDefault(docId, 0);
                    score += count / length * idf.get(term);
                }
                if (score > 0) {
                    scored.add(new SearchResult(docId, score));
                }
            }
            return best(scored, k);
        }
    }

    private static List<SearchResult> best(List<SearchResult> results, int k) {
        Collections.sort(results, (a, b) -> {
            int byScore = Double.compare(b.score, a.score);
            return byScore != 0 ? byScore : Integer.compare(a.docId, b.docId);
        });
        return new ArrayList<>(results.subList(0, Math.min(k, results.size())));
    }

    static List<String> tokenize(String text) {
        List<String> tokens = new ArrayList<>();
        for (String part : text.toLowerCase().replaceAll("[^a-z0-9\\s]", "").split("\\s+")) {
            if (!part.isEmpty()) {
                tokens.add(part);
            }
        }
        return tokens;
    }

    private final List<Shard> shards = new ArrayList<>();

    public ShardedSearch(int numShards) {
        if (numShards < 1) {
            throw new IllegalArgumentException("numShards must be >= 1");
        }
        for (int i = 0; i < numShards; i++) {
            shards.add(new Shard());
        }
    }

    public int shardFor(int docId) {
        return Math.floorMod(docId, shards.size());
    }

    public void addDocument(int docId, String text) {
        shards.get(shardFor(docId)).add(docId, tokenize(text));
    }

    public int size() {
        int total = 0;
        for (Shard shard : shards) {
            total += shard.docLengths.size();
        }
        return total;
    }

    /** Doc ids held by one shard, ascending (for tests and the demo). */
    public List<Integer> shardDocIds(int shard) {
        List<Integer> ids = new ArrayList<>(shards.get(shard).docLengths.keySet());
        Collections.sort(ids);
        return ids;
    }

    public List<SearchResult> search(String query, String operator, int topK) {
        if (topK < 1) {
            throw new IllegalArgumentException("topK must be >= 1");
        }
        List<String> terms = new ArrayList<>(new LinkedHashSet<>(tokenize(query)));
        if (terms.isEmpty()) {
            return new ArrayList<>();
        }
        int nDocs = size();
        // Phase 1 (DFS): global document frequency per term.
        Map<String, Double> idf = new HashMap<>();
        for (String term : terms) {
            int df = 0;
            for (Shard shard : shards) {
                df += shard.docFreq(term);
            }
            idf.put(term, df == 0 ? 0.0 : Math.log((1.0 + nDocs) / (1.0 + df)) + 1.0);
        }
        // Phase 2: every shard returns its local topK, the coordinator merges.
        List<SearchResult> partial = new ArrayList<>();
        for (Shard shard : shards) {
            partial.addAll(shard.topK(terms, operator, idf, topK));
        }
        return best(partial, topK);
    }
}
