import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ShardedSearchV3Test {

    private static final String[][] DOCS = {
        {"1", "the quick brown fox"},
        {"2", "quick quick dog"},
        {"3", "lazy dog"},
        {"4", "fox and dog and fox"},
        {"5", "nothing here"},
        {"6", "brown dog"},
        {"7", "quick brown dog jumps"},
    };

    private ShardedSearch sharded(int n) {
        ShardedSearch eng = new ShardedSearch(n);
        for (String[] d : DOCS) {
            eng.addDocument(Integer.parseInt(d[0]), d[1]);
        }
        return eng;
    }

    private List<Integer> ids(List<ShardedSearch.SearchResult> results) {
        java.util.ArrayList<Integer> out = new java.util.ArrayList<>();
        for (ShardedSearch.SearchResult r : results) {
            out.add(r.docId);
        }
        return out;
    }

    @Test
    public void testResultsAreIdenticalForEveryShardCount() {
        String[][] queries = {{"quick dog", "OR"}, {"dog fox", "AND"}, {"dog", "OR"}, {"quick brown dog", "AND"}};
        for (String[] q : queries) {
            List<ShardedSearch.SearchResult> one = sharded(1).search(q[0], q[1], 100);
            for (int shards : new int[]{2, 3, 7, 20}) {
                List<ShardedSearch.SearchResult> many = sharded(shards).search(q[0], q[1], 100);
                assertEquals(ids(one), ids(many));
                for (int i = 0; i < one.size(); i++) {
                    assertEquals(one.get(i).score, many.get(i).score, 1e-12);
                }
            }
        }
    }

    @Test
    public void testSingleShardMatchesHandComputedTfIdf() {
        // N=7, df("fox")=2: idf = ln(8/3) + 1. Doc 1 has fox once in 4 terms.
        List<ShardedSearch.SearchResult> r = sharded(1).search("fox", "OR", 10);
        double idf = Math.log(8.0 / 3.0) + 1.0;
        assertEquals(4, r.get(0).docId);
        assertEquals(2.0 / 5.0 * idf, r.get(0).score, 1e-12);
        assertEquals(1.0 / 4.0 * idf, r.get(1).score, 1e-12);
    }

    @Test
    public void testDocumentsAreRoutedByDocIdModuloShardCount() {
        ShardedSearch eng = sharded(3);
        assertEquals(1, eng.shardFor(1));
        assertEquals(0, eng.shardFor(3));
        assertEquals(2, eng.shardFor(5));
        assertEquals(Arrays.asList(3, 6), eng.shardDocIds(0));
        assertEquals(Arrays.asList(1, 4, 7), eng.shardDocIds(1));
        assertEquals(Arrays.asList(2, 5), eng.shardDocIds(2));
        assertEquals(7, eng.size());
    }

    @Test
    public void testTopKKeepsTheBestResultsAcrossShards() {
        ShardedSearch eng = sharded(3);
        List<Integer> full = ids(eng.search("dog", "OR", 100));
        assertEquals(5, full.size());
        for (int k = 1; k <= 3; k++) {
            assertEquals(full.subList(0, k), ids(eng.search("dog", "OR", k)));
        }
    }

    @Test
    public void testScoreDoesNotDependOnWhichShardHoldsTheDocument() {
        ShardedSearch eng = new ShardedSearch(3);
        eng.addDocument(3, "red apple");
        eng.addDocument(4, "red apple");
        eng.addDocument(5, "red apple");
        eng.addDocument(6, "green pear");
        List<ShardedSearch.SearchResult> r = eng.search("apple", "OR", 10);
        assertEquals(Arrays.asList(3, 4, 5), ids(r));
        assertEquals(r.get(0).score, r.get(1).score, 0.0);
        assertEquals(r.get(1).score, r.get(2).score, 0.0);
    }

    @Test
    public void testEqualScoresAcrossShardsSortByDocId() {
        ShardedSearch eng = new ShardedSearch(4);
        for (int id : new int[]{9, 2, 7, 4}) {
            eng.addDocument(id, "same words");
        }
        assertEquals(Arrays.asList(2, 4, 7, 9), ids(eng.search("same", "OR", 10)));
        assertEquals(Arrays.asList(2, 4), ids(eng.search("same", "OR", 2)));
    }

    @Test
    public void testAndNeedsEveryTermAndMissingTermsReturnNothing() {
        ShardedSearch eng = sharded(3);
        assertEquals(Arrays.asList(2, 7), ids(eng.search("quick dog", "AND", 10)));
        assertTrue(eng.search("quick zzz", "AND", 10).isEmpty());
        assertTrue(eng.search("zzz quick", "AND", 10).isEmpty());
        assertTrue(eng.search("zzz", "OR", 10).isEmpty());
        assertTrue(eng.search("   ", "OR", 10).isEmpty());
        assertEquals(ids(eng.search("dog", "OR", 10)), ids(eng.search("dog zzz", "OR", 10)));
    }

    @Test
    public void testReAddingADocumentReplacesItsOldTerms() {
        ShardedSearch eng = sharded(3);
        eng.addDocument(3, "sunny beach");
        assertEquals(7, eng.size());
        assertTrue(!ids(eng.search("lazy", "OR", 10)).contains(3));
        assertEquals(Arrays.asList(3), ids(eng.search("beach", "OR", 10)));
    }

    @Test
    public void testDuplicateQueryTermsCountOnce() {
        ShardedSearch eng = sharded(3);
        List<ShardedSearch.SearchResult> a = eng.search("dog dog", "OR", 10);
        List<ShardedSearch.SearchResult> b = eng.search("dog", "OR", 10);
        assertEquals(ids(b), ids(a));
        assertEquals(b.get(0).score, a.get(0).score, 0.0);
    }

    @Test
    public void testInvalidArgumentsThrow() {
        assertThrows(IllegalArgumentException.class, () -> new ShardedSearch(0));
        assertThrows(IllegalArgumentException.class, () -> sharded(2).search("dog", "OR", 0));
    }

    @Test
    public void testTokenizerLowercasesAndStripsPunctuation() {
        ShardedSearch eng = new ShardedSearch(2);
        eng.addDocument(1, "Hello, WORLD!");
        assertEquals(Arrays.asList(1), ids(eng.search("hello world", "AND", 10)));
        assertEquals(Arrays.asList(1), ids(eng.search("HELLO!!", "OR", 10)));
    }

    @Test
    public void testTiesInsideOneShardSortByDocId() {
        ShardedSearch eng = new ShardedSearch(1);
        for (int id : new int[]{9, 2, 7}) {
            eng.addDocument(id, "same words");
        }
        assertEquals(Arrays.asList(2, 7, 9), ids(eng.search("same", "OR", 10)));
        assertEquals(Arrays.asList(2, 7), ids(eng.search("same", "OR", 2)));
    }

    @Test
    public void testNegativeDocIdsRouteToAValidShard() {
        ShardedSearch eng = new ShardedSearch(3);
        assertEquals(2, eng.shardFor(-1));
        eng.addDocument(-1, "neg doc");
        assertEquals(Arrays.asList(-1), ids(eng.search("neg", "OR", 10)));
    }

    @Test
    public void testShardDocIdsAreReportedInAscendingOrder() {
        ShardedSearch eng = new ShardedSearch(1);
        eng.addDocument(17, "a");
        eng.addDocument(1, "b");
        eng.addDocument(33, "c");
        assertEquals(Arrays.asList(1, 17, 33), eng.shardDocIds(0));
    }

    @Test
    public void testReAddingADocumentKeepsTheTermsOtherDocumentsStillUse() {
        ShardedSearch eng = new ShardedSearch(1);
        eng.addDocument(1, "a b");
        eng.addDocument(2, "a c");
        eng.addDocument(1, "a");
        assertEquals(Arrays.asList(1, 2), ids(eng.search("a", "OR", 10)));
        assertEquals(Arrays.asList(2), ids(eng.search("c", "OR", 10)));
        assertTrue(eng.search("b", "OR", 10).isEmpty());
    }

    @Test
    public void testReAddingKeepsTheOtherDocumentsFindableForASharedTerm() {
        ShardedSearch eng = sharded(3);
        eng.addDocument(3, "sunny beach");
        List<Integer> found = ids(eng.search("dog", "OR", 100));
        java.util.Collections.sort(found);
        assertEquals(Arrays.asList(2, 4, 6, 7), found);
    }

    @Test
    public void testTopKOrdersByDescendingScoreInsideOneShard() {
        ShardedSearch eng = new ShardedSearch(1);
        eng.addDocument(1, "a b b b");
        eng.addDocument(2, "a");
        eng.addDocument(3, "a b b b b b");
        assertEquals(Arrays.asList(2), ids(eng.search("a", "OR", 1)));
        assertEquals(Arrays.asList(2, 1), ids(eng.search("a", "OR", 2)));
    }
}
