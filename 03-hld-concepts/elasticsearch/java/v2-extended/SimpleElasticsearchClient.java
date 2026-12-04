package v2extended;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Interview-scale in-memory search client with filtering and ranked search.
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

    private static int count(List<String> words, String term) {
        int total = 0;
        for (String word : words) {
            if (word.equals(term)) {
                total++;
            }
        }
        return total;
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

    public void index(Document document) {
        documents.add(document);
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

    /**
     * Whole-word search, best match first. A document scores TITLE_WEIGHT for each time a query word
     * appears in its title and 1 for each time it appears in its body. Repeated query words count once.
     * Documents that score 0 are left out, and equal scores keep the order the documents were indexed in.
     */
    public List<Document> searchRanked(String query) {
        List<String> terms = distinctTerms(query);
        List<int[]> scored = new ArrayList<>();
        for (int position = 0; position < documents.size(); position++) {
            Document document = documents.get(position);
            List<String> titleWords = tokenize(document.title);
            List<String> bodyWords = tokenize(document.body);
            int score = 0;
            for (String term : terms) {
                score += TITLE_WEIGHT * count(titleWords, term) + count(bodyWords, term);
            }
            if (score > 0) {
                scored.add(new int[] {score, position});
            }
        }
        scored.sort(Comparator.<int[]>comparingInt(entry -> -entry[0]).thenComparingInt(entry -> entry[1]));
        List<Document> results = new ArrayList<>();
        for (int[] entry : scored) {
            results.add(documents.get(entry[1]));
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
    }
}
