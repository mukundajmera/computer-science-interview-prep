import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class PostTest {

    @Test
    public void testPostInitializationAndGetters() {
        Post post = new Post("p1", "user1", "http://img.com", "Hello", 1000L);
        
        Assertions.assertEquals("p1", post.getPostId());
        Assertions.assertEquals("user1", post.getAuthorId());
        Assertions.assertEquals("http://img.com", post.getMediaUrl());
        Assertions.assertEquals("Hello", post.getCaption());
        Assertions.assertEquals(1000L, post.getTimestamp());
        Assertions.assertEquals(0, post.getLikeCount());
    }

    @Test
    public void testPostWithEmptyFields() {
        Post post = new Post("", "", "", "", 0L);
        
        Assertions.assertEquals("", post.getPostId());
        Assertions.assertEquals("", post.getCaption());
        Assertions.assertEquals(0L, post.getTimestamp());
    }

    @Test
    public void testIncrementLikeCount() {
        Post post = new Post("p1", "u1", "url", "cap", 100L);
        
        post.incrementLikeCount();
        post.incrementLikeCount();
        
        Assertions.assertEquals(2, post.getLikeCount());
    }
}
