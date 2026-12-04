import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import v3optimized.SimpleElasticsearchClient;
import v3optimized.SimpleElasticsearchClient.Document;

/** Tests for the v3 search client: ranked search (inherited from v2) read from an inverted index. */
public class SimpleElasticsearchClientV3Test {
    final SimpleElasticsearchClient client = new SimpleElasticsearchClient();

    void add(String id, String title, String body) {
        client.index(new Document(id, title, body, new HashSet<>()));
    }

    static List<String> ids(List<Document> documents) {
        List<String> out = new ArrayList<>();
        for (Document document : documents) out.add(document.id);
        return out;
    }

    @Test
    public void tokenizeLowercasesAndSplitsOnAnythingButLettersAndDigits() {
        assertEquals(Arrays.asList("cache", "aside", "v2", "ok"), SimpleElasticsearchClient.tokenize("Cache-Aside, v2!  OK"));
        assertTrue(SimpleElasticsearchClient.tokenize(" -- ").isEmpty());
    }

    @Test
    public void titleWeightIsTwo() {
        assertEquals(2, SimpleElasticsearchClient.TITLE_WEIGHT);
    }

    @Test
    public void v1TextSearchAndTagFilterStillWork() {
        Set<String> tags = new HashSet<>();
        tags.add("search");
        client.index(new Document("1", "Search Engine", "Inverted indexes", tags));
        add("2", "Cache", "Redis");
        assertEquals(Arrays.asList("1"), ids(client.searchText("INVERTED")));
        assertEquals(Arrays.asList("1"), ids(client.searchText("engi")));
        assertEquals(Arrays.asList("1"), ids(client.filterByTag("search")));
        assertTrue(client.filterByTag("none").isEmpty());
    }

    @Test
    public void moreOccurrencesRankFirst() {
        add("1", "Guide", "search");
        add("2", "Guide", "search search search");
        add("3", "Guide", "search search");
        assertEquals(Arrays.asList("2", "3", "1"), ids(client.searchRanked("search")));
    }

    @Test
    public void aTitleMatchCountsDoubleABodyMatch() {
        add("1", "Other", "search search");
        add("2", "Search", "other");
        add("3", "Other", "search");
        assertEquals(Arrays.asList("1", "2", "3"), ids(client.searchRanked("search")));
        add("4", "Search search", "x");
        assertEquals(Arrays.asList("4", "1", "2", "3"), ids(client.searchRanked("search")));
    }

    @Test
    public void equalScoresKeepIndexOrder() {
        for (String id : new String[] {"a", "b", "c", "d"}) add(id, "x", "search");
        assertEquals(Arrays.asList("a", "b", "c", "d"), ids(client.searchRanked("search")));
    }

    @Test
    public void distinctQueryWordsAddUp() {
        add("1", "x", "cache");
        add("2", "x", "cache index");
        add("3", "x", "index");
        assertEquals(Arrays.asList("2", "1", "3"), ids(client.searchRanked("cache index")));
        assertEquals(Arrays.asList("2", "1", "3"), ids(client.searchRanked("index cache")));
    }

    @Test
    public void aRepeatedQueryWordCountsOnce() {
        add("1", "x", "cache cache");
        add("2", "x", "cache index index");
        assertEquals(Arrays.asList("2", "1"), ids(client.searchRanked("cache index index index")));
        assertEquals(Arrays.asList("1", "2"), ids(client.searchRanked("cache cache cache")));
        add("3", "x", "index index index");
        assertEquals(Arrays.asList("2", "3", "1"), ids(client.searchRanked("cache cache index")));
    }

    @Test
    public void matchingIsWholeWordAndCaseInsensitive() {
        add("1", "Searching", "searches");
        add("2", "SEARCH", "x");
        assertEquals(Arrays.asList("2"), ids(client.searchRanked("search")));
        assertEquals(Arrays.asList("2"), ids(client.searchRanked("Search")));
        assertEquals(Arrays.asList("2"), ids(client.searchRanked("search!")));
    }

    @Test
    public void digitsAreWords() {
        add("1", "x", "http2 and 3");
        assertEquals(Arrays.asList("1"), ids(client.searchRanked("3")));
        assertTrue(client.searchRanked("http").isEmpty());
    }

    @Test
    public void documentsWithoutAMatchAreLeftOut() {
        add("1", "x", "cache");
        assertTrue(client.searchRanked("missing").isEmpty());
        assertTrue(client.searchRanked("").isEmpty());
        assertTrue(client.searchRanked("  !! ").isEmpty());
        assertTrue(new SimpleElasticsearchClient().searchRanked("cache").isEmpty());
    }

    @Test
    public void searchSeesDocumentsIndexedAfterAnEarlierSearch() {
        add("1", "x", "cache");
        assertEquals(Arrays.asList("1"), ids(client.searchRanked("cache")));
        add("2", "cache", "x");
        assertEquals(Arrays.asList("2", "1"), ids(client.searchRanked("cache")));
    }

    @Test
    public void theSameIdIndexedTwiceIsTwoDocuments() {
        add("1", "x", "cache");
        add("1", "x", "cache cache");
        assertEquals(2, client.searchRanked("cache").size());
        assertEquals("cache cache", client.searchRanked("cache").get(0).body);
    }

    @Test
    public void documentFrequencyCountsDocumentsNotOccurrences() {
        add("1", "Search search", "search search");
        add("2", "x", "search");
        add("3", "x", "other");
        assertEquals(2, client.documentFrequency("search"));
        assertEquals(1, client.documentFrequency("other"));
        assertEquals(0, client.documentFrequency("missing"));
        assertEquals(2, client.documentFrequency("SEARCH"));
    }

    @Test
    public void documentFrequencyFollowsLaterIndexing() {
        assertEquals(0, client.documentFrequency("cache"));
        add("1", "x", "cache");
        assertEquals(1, client.documentFrequency("cache"));
        add("2", "Cache", "x");
        assertEquals(2, client.documentFrequency("cache"));
    }

    @Test
    public void titleAndBodyScoresAreSummedPerTerm() {
        add("1", "cache", "cache");
        add("2", "cache", "x");
        add("3", "x", "cache cache cache cache");
        assertEquals(Arrays.asList("3", "1", "2"), ids(client.searchRanked("cache")));
    }

    @Test
    public void equalScoresStayInIndexOrderWhateverOrderTheQueryWordsAreMet() {
        add("0", "x", "alpha");
        add("1", "x", "beta");
        add("2", "x", "gamma");
        assertEquals(Arrays.asList("0", "1", "2"), ids(client.searchRanked("gamma beta alpha")));
        assertEquals(Arrays.asList("0", "1", "2"), ids(client.searchRanked("beta gamma alpha")));
    }

    @Test
    public void punctuationAloneIsNotAWord() {
        client.index(new Document("1", "!Hi", "x", null));
        assertTrue(client.searchRanked("!").isEmpty());
        assertTrue(client.searchRanked("").isEmpty());
        assertEquals(Arrays.asList("hi"), SimpleElasticsearchClient.tokenize("!Hi"));
        assertEquals(0, client.documentFrequency(""));
    }
}
