import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import java.util.Optional;

public class InMemoryLiveCommentsStreamServiceTest {

    @Test
    public void testCreateAndGetById() {
        InMemoryLiveCommentsStreamService service = new InMemoryLiveCommentsStreamService();
        String payload = "Hello World";
        String commentId = service.create("user1", payload);
        
        Optional<String> retrieved = service.getById(commentId);
        
        Assertions.assertTrue(retrieved.isPresent());
        Assertions.assertEquals(payload, retrieved.get());
    }

    @Test
    public void testReplayWithEmptyInputReturnsEmptyList() {
        InMemoryLiveCommentsStreamService service = new InMemoryLiveCommentsStreamService();
        
        // Test with empty stream
        InMemoryLiveCommentsStreamService.ReplayResult result = service.replay("non-existent", null, 10);
        
        Assertions.assertNotNull(result.comments);
        Assertions.assertEquals(0, result.comments.size());
        Assertions.assertFalse(result.gap);
    }

    @Test
    public void testPostCommentRejectsEmptyBody() {
        InMemoryLiveCommentsStreamService service = new InMemoryLiveCommentsStreamService();
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            service.postComment("stream1", "user1", "");
        });
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            service.postComment("stream1", "user1", null);
        });
    }
}
