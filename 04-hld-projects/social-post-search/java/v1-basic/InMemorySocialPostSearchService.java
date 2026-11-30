import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.LongSupplier;

/**
 * In-memory v1 core for social post search: a write path maintaining an
 * inverted index, whitespace query parsing with AND semantics, TF-IDF
 * ranking, and index refresh on edit/delete.
 *
 * Semantics (same as the Python v1):
 * - Tokenization: lowercase, split on non-alphanumeric runs.
 * - A query's terms are ANDed: a hit must contain every term.
 * - Score: sum over terms of tf(term, post) * idf(term), where
 *   idf = ln((1 + totalPosts) / (1 + postingCount)) + 1; ties break by
 *   recency (newer first), then post id.
 * - Refresh: editing a post removes its old postings and re-indexes the
 *   new text; deleting removes all of its postings.
 *
 * Boundary mapping (public interface names kept): create(ownerId, payload)
 * publishes a post with text payload; getById(id) returns the post
 * summary; mutate(id, payload, key) replaces the post's text and refreshes
 * the index, idempotent per key.
 */
public final class InMemorySocialPostSearchService implements SocialPostSearchService {
    private final Map<String, Post> posts = new HashMap<>();
    private final Map<String, Set<String>> invertedIndex = new HashMap<>();  // term -> post ids
    private final Set<String> appliedMutations = new HashSet<>();
    private final LongSupplier clockMs;

    public InMemorySocialPostSearchService() {
        this(System::currentTimeMillis);
    }

    public InMemorySocialPostSearchService(LongSupplier clockMs) {
        this.clockMs = clockMs;
    }

    static List<String> tokenize(String text) {
        List<String> tokens = new ArrayList<>();
        for (String raw : text.toLowerCase().split("[^a-z0-9]+")) {
            if (!raw.isEmpty()) {
                tokens.add(raw);
            }
        }
        return tokens;
    }

    // --- write path -------------------------------------------------------------
    public synchronized Post publishPost(String authorId, String text) {
        Post post = new Post(UUID.randomUUID().toString(), authorId, text,
                Instant.ofEpochMilli(clockMs.getAsLong()));
        posts.put(post.postId, post);
        index(post);
        return post;
    }

    private void index(Post post) {
        for (String term : new HashSet<>(tokenize(post.text))) {
            invertedIndex.computeIfAbsent(term, k -> new HashSet<>()).add(post.postId);
        }
    }

    /** Index refresh: drop the post's old postings, then re-index its current text. */
    private void reindex(Post post, String oldText) {
        for (String term : new HashSet<>(tokenize(oldText))) {
            Set<String> ids = invertedIndex.get(term);
            if (ids != null) {
                ids.remove(post.postId);
                if (ids.isEmpty()) {
                    invertedIndex.remove(term);
                }
            }
        }
        index(post);
    }

    public synchronized Optional<Post> editPost(String postId, String newText) {
        Post post = posts.get(postId);
        if (post == null) {
            return Optional.empty();
        }
        String oldText = post.text;
        post.text = newText;
        reindex(post, oldText);
        return Optional.of(post);
    }

    public synchronized boolean deletePost(String postId) {
        Post post = posts.remove(postId);
        if (post == null) {
            return false;
        }
        for (String term : new HashSet<>(tokenize(post.text))) {
            Set<String> ids = invertedIndex.get(term);
            if (ids != null) {
                ids.remove(postId);
                if (ids.isEmpty()) {
                    invertedIndex.remove(term);
                }
            }
        }
        return true;
    }

    // --- query path -------------------------------------------------------------
    /** Parse the query into lowercase terms (AND semantics) and rank matches. */
    public synchronized List<PostHit> search(String query, int limit) {
        List<String> terms = tokenize(query);
        if (terms.isEmpty() || limit <= 0) {
            return List.of();
        }
        Set<String> candidateIds = null;
        for (String term : terms) {
            Set<String> ids = invertedIndex.getOrDefault(term, Set.of());
            candidateIds = candidateIds == null ? new HashSet<>(ids) : intersect(candidateIds, ids);
        }
        if (candidateIds == null || candidateIds.isEmpty()) {
            return List.of();
        }
        int totalPosts = posts.size();
        List<PostHit> hits = new ArrayList<>();
        for (String postId : candidateIds) {
            Post post = posts.get(postId);
            if (post == null) {
                continue;
            }
            List<String> docTokens = tokenize(post.text);
            double score = 0.0;
            for (String term : terms) {
                long tf = docTokens.stream().filter(term::equals).count();
                int df = invertedIndex.getOrDefault(term, Set.of()).size();
                score += tf * (Math.log((1.0 + totalPosts) / (1.0 + df)) + 1.0);
            }
            hits.add(new PostHit(post, score));
        }
        hits.sort((a, b) -> {
            int byScore = Double.compare(b.score, a.score);
            if (byScore != 0) return byScore;
            int byRecency = b.post.createdAt.compareTo(a.post.createdAt);
            return byRecency != 0 ? byRecency : a.post.postId.compareTo(b.post.postId);
        });
        return new ArrayList<>(hits.subList(0, Math.min(limit, hits.size())));
    }

    private static Set<String> intersect(Set<String> a, Set<String> b) {
        Set<String> out = new HashSet<>(a);
        out.retainAll(b);
        return out;
    }

    // --- SocialPostSearchService boundary ----------------------------------------
    @Override
    public String create(String ownerId, String payload) {
        return publishPost(ownerId, payload).postId;
    }

    @Override
    public synchronized Optional<String> getById(String id) {
        Post post = posts.get(id);
        return post == null ? Optional.empty() : Optional.of(post.summary());
    }

    /** Replace a post's text (refreshing the index) once per idempotency key. */
    @Override
    public synchronized void mutate(String id, String mutationPayload, String idempotencyKey) {
        if (appliedMutations.contains(idempotencyKey)) {
            return;
        }
        editPost(id, mutationPayload);
        appliedMutations.add(idempotencyKey);
    }
}
