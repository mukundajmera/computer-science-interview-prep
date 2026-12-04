package v3optimized;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Interview-scale in-memory search client with ranked search over an inverted index.
 */
public class SimpleElasticsearchClient {
    public static final int TITLE_WEIGHT = 2;

    public static final class Document {
        public final String id;
        public final String title;
        public final String body;
        public final Set<String> tags;

        public Document(String id, String title, String body, Set<String> tags) {
            this.id = id;
            this.title = title;
            this.body = body;
            this.tags = tags == null ? new HashSet<>() : tags;
        }
    }

    /** Lowercase words made of letters and digits. */
    public static List<String> tokenize(String text) {
        List<String> words = new ArrayList<>();
        for (String word : text.toLowerCase().split("[^a-z0-9]+")) {
            if (!word.isEmpty()) {
                words.add(word);
            }
        }
        return words;
    }

    private static List<String> distinctTerms(String query) {
        List<String> terms = new ArrayList<>();
        for (String term : tokenize(query)) {
            if (!terms.contains(term)) {
                terms.add(term);
            }
        }
        return terms;
    }

    private final List<Document> documents = new ArrayList<>();
    // term -> (position of the document -> score that document earns for the term)
    private final Map<String, Map<Integer, Integer>> postings = new HashMap<>();

    public void index(Document document) {
        int position = documents.size();
        documents.add(document);
        Map<String, Integer> earned = new HashMap<>();
        for (String word : tokenize(document.title)) {
            earned.merge(word, TITLE_WEIGHT, Integer::sum);
        }
        for (String word : tokenize(document.body)) {
            earned.merge(word, 1, Integer::sum);
        }
        for (Map.Entry<String, Integer> entry : earned.entrySet()) {
            postings.computeIfAbsent(entry.getKey(), ignored -> new HashMap<>()).put(position, entry.getValue());
        }
    }

    public List<Document> searchText(String query) {
        List<Document> results = new ArrayList<>();
        String needle = query.toLowerCase();
        for (Document document : documents) {
            if (document.title.toLowerCase().contains(needle)
                || document.body.toLowerCase().contains(needle)) {
                results.add(document);
            }
        }
        return results;
    }

    public List<Document> filterByTag(String tag) {
        List<Document> results = new ArrayList<>();
        for (Document document : documents) {
            if (document.tags.contains(tag)) {
                results.add(document);
            }
        }
        return results;
    }

    /** How many documents contain the word (0 if none). */
    public int documentFrequency(String term) {
        Map<Integer, Integer> posting = postings.get(term.toLowerCase());
        return posting == null ? 0 : posting.size();
    }

    /**
     * Whole-word search, best match first, read from the inverted index. A document scores TITLE_WEIGHT
     * for each time a query word appears in its title and 1 for each time it appears in its body.
     * Repeated query words count once. Documents that score 0 are left out, and equal scores keep the
     * order the documents were indexed in.
     */
    public List<Document> searchRanked(String query) {
        Map<Integer, Integer> scores = new LinkedHashMap<>();
        for (String term : distinctTerms(query)) {
            Map<Integer, Integer> posting = postings.get(term);
            if (posting != null) {
                for (Map.Entry<Integer, Integer> entry : posting.entrySet()) {
                    scores.merge(entry.getKey(), entry.getValue(), Integer::sum);
                }
            }
        }
        List<Map.Entry<Integer, Integer>> ranked = new ArrayList<>(scores.entrySet());
        ranked.sort(Map.Entry.<Integer, Integer>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()));
        List<Document> results = new ArrayList<>();
        for (Map.Entry<Integer, Integer> entry : ranked) {
            results.add(documents.get(entry.getKey()));
        }
        return results;
    }

    public static void main(String[] args) {
        SimpleElasticsearchClient client = new SimpleElasticsearchClient();
        Set<String> tags = new HashSet<>();
        tags.add("search");
        client.index(new Document("1", "Design Search", "Elasticsearch basics", tags));
        client.index(new Document("2", "Cache Guide", "Redis cache-aside pattern search", new HashSet<>()));
        StringBuilder ids = new StringBuilder();
        for (Document document : client.searchRanked("search")) {
            ids.append(document.id).append(' ');
        }
        System.out.println("searchRanked('search') -> " + ids.toString().trim());
        System.out.println("documentFrequency('search') -> " + client.documentFrequency("search"));
    }
}
