import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class FeedComposerTest {

    @Test
    public void testComposeFeedReturnsEmptyListForNewUser() {
        FollowGraphService followGraph = new FollowGraphService(10);
        MediaStorageGateway storage = new MediaStorageGateway();
        MediaPostServiceV2 postService = new MediaPostServiceV2(followGraph, storage);
        FeedComposer composer = new FeedComposer(postService, followGraph);

        List<PostMetadata> feed = composer.composeFeed("user1", null, 10);
        
        Assertions.assertNotNull(feed);
        Assertions.assertEquals(0, feed.size());
    }

    @Test
    public void testComposeFeedWithZeroLimitReturnsEmptyList() {
        FollowGraphService followGraph = new FollowGraphService(10);
        MediaStorageGateway storage = new MediaStorageGateway();
        MediaPostServiceV2 postService = new MediaPostServiceV2(followGraph, storage);
        FeedComposer composer = new FeedComposer(postService, followGraph);

        // Create a post so there is data to limit
        postService.createPost("user1", "data", "caption");

        List<PostMetadata> feed = composer.composeFeed("user1", null, 0);
        
        Assertions.assertEquals(0, feed.size());
    }

    @Test
    public void testComposeFeedThrowsExceptionOnInvalidCursorFormat() {
        FollowGraphService followGraph = new FollowGraphService(10);
        MediaStorageGateway storage = new MediaStorageGateway();
        MediaPostServiceV2 postService = new MediaPostServiceV2(followGraph, storage);
        FeedComposer composer = new FeedComposer(postService, followGraph);

        // Passing a malformed cursor that doesn't contain an underscore
        Assertions.assertThrows(Exception.class, () -> {
            composer.composeFeed("user1", "invalid_cursor_format", 10);
        });
    }
}
