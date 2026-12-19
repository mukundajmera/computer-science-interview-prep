package v1_basic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class LiveCommentTest {

    @Test
    public void testLiveCommentConstructorAndGetters() {
        String id = "c1";
        String video = "v1";
        String user = "u1";
        String msg = "hello";
        long time = 12345L;
        long seq = 1L;

        LiveComment comment = new LiveComment(id, video, user, msg, time, seq);

        Assertions.assertEquals(id, comment.getCommentId());
        Assertions.assertEquals(video, comment.getVideoId());
        Assertions.assertEquals(user, comment.getUserId());
        Assertions.assertEquals(msg, comment.getMessage());
        Assertions.assertEquals(time, comment.getTimestamp());
        Assertions.assertEquals(seq, comment.getSequenceNumber());
    }

    @Test
    public void testLiveCommentWithEmptyStrings() {
        LiveComment comment = new LiveComment("", "", "", "", 0L, 0L);

        Assertions.assertEquals("", comment.getCommentId());
        Assertions.assertEquals("", comment.getMessage());
        Assertions.assertEquals(0L, comment.getTimestamp());
    }

    @Test
    public void testLiveCommentNullHandling() {
        // The constructor does not perform null checks, so passing null should be allowed
        // and the object should store the null references.
        LiveComment comment = new LiveComment(null, null, null, null, -1L, -1L);

        Assertions.assertNull(comment.getCommentId());
        Assertions.assertNull(comment.getMessage());
        Assertions.assertEquals(-1L, comment.getSequenceNumber());
    }
}
