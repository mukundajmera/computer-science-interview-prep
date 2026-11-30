import java.time.Instant;

/** A single comment in a stream's append-only log. */
public final class Comment {
    public final String commentId;
    public final String streamId;
    public final String authorId;
    public String body;
    public final String cursor;      // "p01:<12-digit monotonic seq>"
    public final Instant serverTs;
    public boolean visible;          // moderation flag

    Comment(String commentId, String streamId, String authorId, String body,
            String cursor, Instant serverTs) {
        this.commentId = commentId;
        this.streamId = streamId;
        this.authorId = authorId;
        this.body = body;
        this.cursor = cursor;
        this.serverTs = serverTs;
        this.visible = true;
    }
}
