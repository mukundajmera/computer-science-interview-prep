/** One search result: the post plus its relevance score. */
public final class PostHit {
    public final Post post;
    public final double score;

    PostHit(Post post, double score) {
        this.post = post;
        this.score = score;
    }
}
