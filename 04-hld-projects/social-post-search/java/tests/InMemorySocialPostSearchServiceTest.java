import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;
import java.util.Optional;

public class InMemorySocialPostSearchServiceTest {

    @Test
    public void testPublishAndSearchPost() {
        InMemorySocialPostSearchService service = new InMemorySocialPostSearchService();
        String author = "user1";
        String text = "hello world";
        String postId = service.create(author, text);

        List<PostHit> hits = service.search("hello", 10);

        Assertions.assertEquals(1, hits.size());
        Assertions.assertEquals(postId, hits.get(0).post.postId);
        Assertions.assertEquals(text, hits.get(0).post.text);
    }

    @Test
    public void testSearchWithEmptyQueryReturnsNoResults() {
        InMemorySocialPostSearchService service = new InMemorySocialPostSearchService();
        service.create("user1", "content");

        List<PostHit> hits = service.search("", 10);

        Assertions.assertEquals(0, hits.size());
    }

    @Test
    public void testMutateIdempotency() {
        InMemorySocialPostSearchService service = new InMemorySocialPostSearchService();
        String postId = service.create("user1", "initial");
        String key = "unique-key";

        service.mutate(postId, "updated", key);
        service.mutate(postId, "malicious-update", key);

        Optional<String> summary = service.getById(postId);
        Assertions.assertTrue(summary.isPresent());
        // Should contain "updated" not "malicious-update" due to idempotency
        Assertions.assertTrue(summary.get().contains("7 chars")); 
    }
}
