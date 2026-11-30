import java.time.Instant;

/** An indexed social post. */
public final class Post {
    public final String postId;
    public final String authorId;
    public String text;
    public final Instant createdAt;

    Post(String postId, String authorId, String text, Instant createdAt) {
        this.postId = postId;
        this.authorId = authorId;
        this.text = text;
        this.createdAt = createdAt;
    }

    public String summary() {
        return "Post{" + postId + ", by " + authorId + ", " + text.length() + " chars}";
    }
}
