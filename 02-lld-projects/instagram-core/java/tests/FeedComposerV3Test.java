import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class FeedComposerV3Test {

    @Test
    public void testComposeFeedReturnsEmptyListForNewUser() {
        DistributedRepository repo = new DistributedRepository();
        IdempotencyStore idStore = new IdempotencyStore();
        FollowGraphServiceV3 followGraph = new FollowGraphServiceV3(10);
        MediaPostServiceV3 postService = new MediaPostServiceV3(repo, idStore, followGraph);
        FeedComposerV3 composer = new FeedComposerV3(postService, followGraph);

        List<PostMetadataV3> feed = composer.composeFeed("user1", null, 10);

        Assertions.assertNotNull(feed);
        Assertions.assertEquals(0, feed.size());
    }

    @Test
    public void testComposeFeedWithInvalidCursorFormatThrowsException() {
        DistributedRepository repo = new DistributedRepository();
        IdempotencyStore idStore = new IdempotencyStore();
        FollowGraphServiceV3 followGraph = new FollowGraphServiceV3(10);
        MediaPostServiceV3 postService = new MediaPostServiceV3(repo, idStore, followGraph);
        FeedComposerV3 composer = new FeedComposerV3(postService, followGraph);

        // The code performs cursor.split("_") and Long.parseLong on the first part.
        // Providing a malformed cursor should trigger a NumberFormatException.
        Assertions.assertThrows(NumberFormatException.class, () -> {
            composer.composeFeed("user1", "invalid_cursor", 10);
        });
    }

    @Test
    public void testComposeFeedReturnsPostWhenUserFollowsSelf() {
        DistributedRepository repo = new DistributedRepository();
        IdempotencyStore idStore = new IdempotencyStore();
        FollowGraphServiceV3 followGraph = new FollowGraphServiceV3(10);
        MediaPostServiceV3 postService = new MediaPostServiceV3(repo, idStore, followGraph);
        FeedComposerV3 composer = new FeedComposerV3(postService, followGraph);

        String userId = "user1";
        String postId = "post1";
        postService.upsert(postId, userId, "media1", "caption", "idempotency1", "us-east");

        List<PostMetadataV3> feed = composer.composeFeed(userId, null, 10);

        Assertions.assertEquals(1, feed.size());
        Assertions.assertEquals(postId, feed.get(0).getPostId());
        Assertions.assertEquals(userId, feed.get(0).getUserId());
    }
}
