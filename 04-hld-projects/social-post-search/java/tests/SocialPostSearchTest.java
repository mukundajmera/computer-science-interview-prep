import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import static org.junit.jupiter.api.Assertions.*;

/** Tests the REAL v1 core in java/v1-basic (no local fakes). */
public class SocialPostSearchTest {

    private InMemorySocialPostSearchService newService() {
        AtomicLong clock = new AtomicLong(1_000_000L);
        return new InMemorySocialPostSearchService(clock::incrementAndGet);
    }

    @Test
    public void testPublishAndAndQuery() {
        InMemorySocialPostSearchService svc = newService();
        svc.publishPost("u1", "hello world from java");
        svc.publishPost("u2", "hello python world");
        svc.publishPost("u3", "unrelated post entirely");

        List<PostHit> hits = svc.search("hello world", 10);
        assertEquals(2, hits.size());  // AND: needs both terms
        assertTrue(svc.search("hello missing", 10).isEmpty());
        assertTrue(svc.search("   ", 10).isEmpty());
    }

    @Test
    public void testCaseAndPunctuationInsensitiveTokenize() {
        InMemorySocialPostSearchService svc = newService();
        svc.publishPost("u1", "Hello, WORLD!");
        assertEquals(1, svc.search("hello world", 10).size());
        assertEquals(1, svc.search("HeLLo", 10).size());
    }

    @Test
    public void testTfIdfRankingPrefersHigherTf() {
        InMemorySocialPostSearchService svc = newService();
        svc.publishPost("u1", "java java java is mentioned a lot");
        svc.publishPost("u2", "java is mentioned once here ok");
        List<PostHit> hits = svc.search("java", 10);
        assertEquals(2, hits.size());
        assertTrue(hits.get(0).score > hits.get(1).score);
        assertTrue(hits.get(0).post.text.startsWith("java java java"));
    }

    @Test
    public void testEditRefreshesIndex() {
        InMemorySocialPostSearchService svc = newService();
        Post post = svc.publishPost("u1", "original content about cats");
        svc.editPost(post.postId, "rewritten content about dogs");
        assertTrue(svc.search("cats", 10).isEmpty());          // old postings gone
        assertEquals(1, svc.search("dogs", 10).size());        // new postings live
        assertEquals(1, svc.search("content", 10).size());     // shared term kept
    }

    @Test
    public void testDeleteRemovesPostings() {
        InMemorySocialPostSearchService svc = newService();
        Post p1 = svc.publishPost("u1", "delete me later");
        svc.publishPost("u2", "delete nothing here");
        assertTrue(svc.deletePost(p1.postId));
        assertFalse(svc.deletePost(p1.postId));  // already gone
        List<PostHit> hits = svc.search("delete", 10);
        assertEquals(1, hits.size());
        assertEquals("delete nothing here", hits.get(0).post.text);
    }

    @Test
    public void testBoundaryCreateGetMutate() {
        InMemorySocialPostSearchService svc = newService();
        String id = svc.create("u1", "first version about apples");
        assertTrue(svc.getById(id).isPresent());
        svc.mutate(id, "second version about oranges", "m1");
        assertTrue(svc.search("apples", 10).isEmpty());
        assertEquals(1, svc.search("oranges", 10).size());
        svc.mutate(id, "third version about pears", "m1");  // replay: no-op
        assertEquals(1, svc.search("oranges", 10).size());
        assertTrue(svc.search("pears", 10).isEmpty());
    }

    @Test
    public void testRecencyBreaksScoreTies() {
        InMemorySocialPostSearchService svc = newService();
        svc.publishPost("u1", "tied score post");
        Post newer = svc.publishPost("u2", "tied score post");
        List<PostHit> hits = svc.search("tied score", 10);
        assertEquals(2, hits.size());
        assertEquals(newer.postId, hits.get(0).post.postId);
    }
}
