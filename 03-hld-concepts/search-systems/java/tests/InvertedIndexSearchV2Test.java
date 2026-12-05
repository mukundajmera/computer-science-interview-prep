import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class InvertedIndexSearchV2Test {

    private static final double EPS = 1e-9;

    // Lengths 4, 2 and 6 give an average length of 4.
    private InvertedIndexSearch engine(double k1, double b) {
        InvertedIndexSearch eng = new InvertedIndexSearch(k1, b);
        eng.addDocument(1, "a b c d");
        eng.addDocument(2, "a a");
        eng.addDocument(3, "x y z w v u");
        return eng;
    }

    private InvertedIndexSearch engine() {
        return engine(1.2, 0.75);
    }

    @Test
    public void testBm25ScoresMatchTheHandWorkedNumbers() {
        // N=3, df=2: idf = ln(1 + 1.5 / 2.5) = ln(1.6).
        double idf = Math.log(1.6);
        List<InvertedIndexSearch.SearchResult> r = engine().search("a", "OR", "bm25");
        assertEquals(2, r.size());
        assertEquals(2, r.get(0).docId);
        assertEquals(1, r.get(1).docId);
        // Doc 1: tf=1, len=avg, norm=1 -> idf.
        assertEquals(idf, r.get(1).score, EPS);
        // Doc 2: tf=2, norm=0.625 -> idf * 4.4 / 2.75 = 1.6 * idf.
        assertEquals(1.6 * idf, r.get(0).score, EPS);
    }

    @Test
    public void testDefaultScoringIsTheV1TfIdf() {
        List<InvertedIndexSearch.SearchResult> r = engine().search("a", "OR");
        assertEquals(2, r.get(0).docId);
        assertEquals(0.25 * (Math.log(4.0 / 3.0) + 1.0), r.get(1).score, EPS);
        List<InvertedIndexSearch.SearchResult> same = engine().search("a", "OR", "tfidf");
        assertEquals(r.get(0).score, same.get(0).score, 0.0);
    }

    @Test
    public void testBm25TermFrequencySaturates() {
        InvertedIndexSearch eng = new InvertedIndexSearch(1.2, 0.0);
        eng.addDocument(1, "a");
        eng.addDocument(2, "a a");
        eng.addDocument(3, "a a a a a a a a");
        eng.addDocument(4, "z");
        double s1 = 0, s2 = 0, s3 = 0;
        for (InvertedIndexSearch.SearchResult r : eng.search("a", "OR", "bm25")) {
            if (r.docId == 1) s1 = r.score;
            if (r.docId == 2) s2 = r.score;
            if (r.docId == 3) s3 = r.score;
        }
        assertTrue(s2 < 2 * s1);
        assertTrue(s3 < 4 * s2);
        assertTrue(s3 < s1 * 2.2);
    }

    private double scoreOf(InvertedIndexSearch eng, int docId) {
        for (InvertedIndexSearch.SearchResult r : eng.search("a", "OR", "bm25")) {
            if (r.docId == docId) {
                return r.score;
            }
        }
        return -1;
    }

    @Test
    public void testLengthNormPenalisesLongDocumentsOnlyWhenBIsPositive() {
        for (double b : new double[]{0.0, 1.0}) {
            InvertedIndexSearch eng = new InvertedIndexSearch(1.2, b);
            eng.addDocument(1, "a b");
            eng.addDocument(2, "a b c d e f g h");
            eng.addDocument(3, "q");
            if (b == 0.0) {
                assertEquals(scoreOf(eng, 1), scoreOf(eng, 2), EPS);
            } else {
                assertTrue(scoreOf(eng, 1) > scoreOf(eng, 2));
            }
        }
    }

    @Test
    public void testBm25AndSearchNeedsEveryTerm() {
        List<InvertedIndexSearch.SearchResult> r = engine().search("a b", "AND", "bm25");
        assertEquals(1, r.size());
        assertEquals(1, r.get(0).docId);
    }

    @Test
    public void testTiesBreakOnDocIdAndEmptyQueryIsEmpty() {
        InvertedIndexSearch eng = new InvertedIndexSearch();
        eng.addDocument(5, "same words");
        eng.addDocument(2, "same words");
        List<InvertedIndexSearch.SearchResult> r = eng.search("same", "OR", "bm25");
        assertEquals(2, r.get(0).docId);
        assertEquals(5, r.get(1).docId);
        assertEquals(r.get(0).score, r.get(1).score, 0.0);
        assertTrue(eng.search("   ", "OR", "bm25").isEmpty());
        assertTrue(eng.search("missing", "OR", "bm25").isEmpty());
    }

    @Test
    public void testUnknownScoringAndBadParametersThrow() {
        assertThrows(IllegalArgumentException.class, () -> engine().search("a", "OR", "pagerank"));
        assertThrows(IllegalArgumentException.class, () -> new InvertedIndexSearch(-0.1, 0.5));
        assertThrows(IllegalArgumentException.class, () -> new InvertedIndexSearch(1.2, 1.5));
        assertThrows(IllegalArgumentException.class, () -> new InvertedIndexSearch(1.2, -0.1));
        new InvertedIndexSearch(0.0, 0.0);
        new InvertedIndexSearch(1.2, 1.0);
    }

    @Test
    public void testATermInEveryDocumentStillScoresAboveZero() {
        InvertedIndexSearch eng = new InvertedIndexSearch();
        eng.addDocument(1, "common");
        eng.addDocument(2, "common");
        for (InvertedIndexSearch.SearchResult r : eng.search("common", "OR", "bm25")) {
            assertTrue(r.score > 0);
        }
    }

    @Test
    public void testQueryWithAnAbsentTermScoresLikeThePresentTermAlone() {
        InvertedIndexSearch eng = engine();
        for (String scoring : new String[]{"tfidf", "bm25"}) {
            List<InvertedIndexSearch.SearchResult> one = eng.search("a", "OR", scoring);
            List<InvertedIndexSearch.SearchResult> two = eng.search("a zzz", "OR", scoring);
            assertEquals(one.size(), two.size());
            for (int i = 0; i < one.size(); i++) {
                assertEquals(one.get(i).docId, two.get(i).docId);
                assertEquals(one.get(i).score, two.get(i).score, 0.0);
            }
        }
    }

    @Test
    public void testTokenizerLowercasesAndStripsPunctuation() {
        InvertedIndexSearch eng = new InvertedIndexSearch();
        eng.addDocument(1, "Hello, WORLD!");
        assertEquals(1, eng.search("hello world", "AND", "bm25").size());
        assertEquals(1, eng.search("HELLO!!", "OR", "bm25").size());
    }

    @Test
    public void testAndSearchIsNotWidenedByADocWithOnlyTheLaterTerm() {
        InvertedIndexSearch eng = engine();
        eng.addDocument(4, "b b b");
        for (String scoring : new String[]{"tfidf", "bm25"}) {
            List<InvertedIndexSearch.SearchResult> r = eng.search("a b", "AND", scoring);
            assertEquals(1, r.size());
            assertEquals(1, r.get(0).docId);
        }
    }

    @Test
    public void testEqualScoresSortByDocIdNotInsertionOrder() {
        InvertedIndexSearch eng = new InvertedIndexSearch();
        eng.addDocument(9, "same words");
        eng.addDocument(2, "same words");
        eng.addDocument(7, "same words");
        for (String scoring : new String[]{"tfidf", "bm25"}) {
            List<InvertedIndexSearch.SearchResult> r = eng.search("same", "OR", scoring);
            assertEquals(2, r.get(0).docId);
            assertEquals(7, r.get(1).docId);
            assertEquals(9, r.get(2).docId);
        }
    }

    @Test
    public void testAndSearchWithAMissingTermIsEmptyWhereverTheTermSits() {
        InvertedIndexSearch eng = engine();
        for (String scoring : new String[]{"tfidf", "bm25"}) {
            assertTrue(eng.search("a zzz", "AND", scoring).isEmpty());
            assertTrue(eng.search("a zzz b", "AND", scoring).isEmpty());
            assertTrue(eng.search("zzz a", "AND", scoring).isEmpty());
        }
    }

    private double score(List<InvertedIndexSearch.SearchResult> r, int docId) {
        for (InvertedIndexSearch.SearchResult x : r) {
            if (x.docId == docId) {
                return x.score;
            }
        }
        return Double.NaN;
    }

    @Test
    public void testCustomK1ChangesTheScores() {
        double idf = Math.log(1.6);
        List<InvertedIndexSearch.SearchResult> flat = engine(0.0, 0.75).search("a", "OR", "bm25");
        assertEquals(idf, score(flat, 1), EPS);
        assertEquals(idf, score(flat, 2), EPS);
        List<InvertedIndexSearch.SearchResult> two = engine(2.0, 0.75).search("a", "OR", "bm25");
        assertEquals(idf, score(two, 1), EPS);
        assertEquals(idf * 6 / 3.25, score(two, 2), EPS);
    }

    @Test
    public void testAbsentQueryTermContributesZeroEvenWhenK1IsZero() {
        List<InvertedIndexSearch.SearchResult> r = engine(0.0, 0.75).search("a x", "OR", "bm25");
        assertEquals(Math.log(1.6), score(r, 1), EPS);
        assertEquals(Math.log(1.6), score(r, 2), EPS);
        assertEquals(Math.log(1 + (3 - 1 + 0.5) / (1 + 0.5)), score(r, 3), EPS);
    }

    @Test
    public void testAverageLengthIsComputedFromTheCorpusWithoutIntegerDivision() {
        InvertedIndexSearch eng = new InvertedIndexSearch();
        eng.addDocument(1, "a");
        eng.addDocument(2, "b b");
        List<InvertedIndexSearch.SearchResult> r = eng.search("a", "OR", "bm25");
        assertEquals(Math.log(2) * 2.2 / 1.9, r.get(0).score, EPS);
    }

    @Test
    public void testDefaultConstructorUsesK1Of1Point2AndBOfPoint75() {
        InvertedIndexSearch eng = new InvertedIndexSearch();
        eng.addDocument(1, "a b c d");
        eng.addDocument(2, "a a");
        eng.addDocument(3, "x y z w v u");
        List<InvertedIndexSearch.SearchResult> r = eng.search("a", "OR", "bm25");
        assertEquals(Math.log(1.6), score(r, 1), EPS);
        assertEquals(1.6 * Math.log(1.6), score(r, 2), EPS);
    }

    @Test
    public void testLowercaseAndOperatorWorksWithBm25() {
        InvertedIndexSearch eng = engine();
        eng.addDocument(4, "b b b");
        List<InvertedIndexSearch.SearchResult> r = eng.search("a b", "and", "bm25");
        assertEquals(1, r.size());
        assertEquals(1, r.get(0).docId);
    }

    @Test
    public void testTfidfOrScoresADocumentMissingOneQueryTerm() {
        InvertedIndexSearch eng = new InvertedIndexSearch();
        eng.addDocument(1, "a b");
        eng.addDocument(2, "a c");
        List<InvertedIndexSearch.SearchResult> r = eng.search("b a", "OR");
        assertEquals(0.5 * 1.0 + 0.5 * (Math.log(1.5) + 1.0), score(r, 1), EPS);
        assertEquals(0.5 * 1.0, score(r, 2), EPS);
    }

    @Test
    public void testResultsAreOrderedByDescendingScoreWithIdsOutOfOrder() {
        InvertedIndexSearch eng = new InvertedIndexSearch();
        eng.addDocument(1, "a b b b");
        eng.addDocument(2, "a b b b b b");
        eng.addDocument(3, "a");
        for (String scoring : new String[]{"tfidf", "bm25"}) {
            List<InvertedIndexSearch.SearchResult> r = eng.search("a", "OR", scoring);
            assertEquals(3, r.get(0).docId);
            assertEquals(1, r.get(1).docId);
            assertEquals(2, r.get(2).docId);
        }
    }

    @Test
    public void testLowerScoringDocumentWithASmallerIdSortsAfterTheBetterOne() {
        InvertedIndexSearch eng = new InvertedIndexSearch();
        eng.addDocument(17, "a");
        eng.addDocument(2, "a b b b b");
        eng.addDocument(3, "a b b b b b b b");
        for (String scoring : new String[]{"tfidf", "bm25"}) {
            List<InvertedIndexSearch.SearchResult> r = eng.search("a", "OR", scoring);
            assertEquals(17, r.get(0).docId);
            assertEquals(2, r.get(1).docId);
            assertEquals(3, r.get(2).docId);
        }
    }
}
