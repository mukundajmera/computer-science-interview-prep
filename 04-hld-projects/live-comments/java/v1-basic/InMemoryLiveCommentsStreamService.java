import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * In-memory v1 core for live comments: a bounded append-only comment log
 * per stream, synchronous fan-out to subscribers with bounded-queue
 * backpressure, and cursor-based replay.
 *
 * Boundary mapping (public interface names kept): create(ownerId, payload)
 * posts a comment by ownerId to the default stream and returns its id;
 * getById(id) fetches a comment body; mutate(id, payload, key) edits a
 * comment body, idempotent per key. The stream-level API (postComment,
 * subscribe, replay) is the real core the DESIGN.md describes.
 *
 * Cursors follow DESIGN.md: "<partition>:<12-digit seq>", v1 uses the
 * single partition p01. The per-stream log retains the last 2,000
 * comments (the DESIGN replay window); replaying from an evicted cursor
 * reports a gap instead of silently skipping.
 */
public final class InMemoryLiveCommentsStreamService implements LiveCommentsStreamService {
    public static final String DEFAULT_STREAM = "default";
    public static final int REPLAY_RETENTION = 2000;
    private static final String PARTITION = "p01";

    /** Result of a replay call; gap=true means the cursor fell out of the buffer. */
    public static final class ReplayResult {
        public final List<Comment> comments;
        public final boolean gap;

        ReplayResult(List<Comment> comments, boolean gap) {
            this.comments = comments;
            this.gap = gap;
        }
    }

    private static final class StreamLog {
        final List<Comment> comments = new ArrayList<>();
        final Map<String, Subscriber> subscribers = new HashMap<>();
        long nextSeq = 0;
    }

    private final Map<String, StreamLog> streams = new HashMap<>();
    private final Map<String, Comment> commentsById = new HashMap<>();
    private final Set<String> appliedMutations = new HashSet<>();

    // --- stream-level core --------------------------------------------------
    public synchronized Comment postComment(String streamId, String authorId, String body) {
        if (body == null || body.isBlank()) {
            throw new IllegalArgumentException("comment body is required");
        }
        StreamLog log = streams.computeIfAbsent(streamId, k -> new StreamLog());
        log.nextSeq++;
        Comment comment = new Comment(
                UUID.randomUUID().toString(), streamId, authorId, body,
                formatCursor(log.nextSeq), Instant.now());
        log.comments.add(comment);
        if (log.comments.size() > REPLAY_RETENTION) {
            log.comments.remove(0);
        }
        commentsById.put(comment.commentId, comment);
        for (Subscriber subscriber : log.subscribers.values()) {
            subscriber.offer(comment);  // overflow lags that subscriber only
        }
        return comment;
    }

    public synchronized void subscribe(String streamId, Subscriber subscriber) {
        streams.computeIfAbsent(streamId, k -> new StreamLog())
                .subscribers.put(subscriber.subscriberId, subscriber);
    }

    public synchronized void unsubscribe(String streamId, String subscriberId) {
        StreamLog log = streams.get(streamId);
        if (log != null) {
            log.subscribers.remove(subscriberId);
        }
    }

    /**
     * Comments strictly after the cursor (oldest first), up to limit.
     * A null/empty cursor replays from the oldest retained comment.
     * gap=true means the cursor is older than the retained window.
     */
    public synchronized ReplayResult replay(String streamId, String cursor, int limit) {
        StreamLog log = streams.get(streamId);
        List<Comment> result = new ArrayList<>();
        if (log == null || limit <= 0) {
            return new ReplayResult(result, false);
        }
        if (cursor == null || cursor.isEmpty()) {
            for (Comment comment : log.comments) {
                if (result.size() == limit) {
                    break;
                }
                result.add(comment);
            }
            return new ReplayResult(result, false);
        }
        long afterSeq = parseSeq(cursor);
        // Gap check: the cursor points before the oldest retained comment.
        if (!log.comments.isEmpty()
                && afterSeq < parseSeq(log.comments.get(0).cursor) - 1) {
            return new ReplayResult(result, true);
        }
        for (Comment comment : log.comments) {
            if (parseSeq(comment.cursor) > afterSeq) {
                if (result.size() == limit) {
                    break;
                }
                result.add(comment);
            }
        }
        return new ReplayResult(result, false);
    }

    private static String formatCursor(long seq) {
        return PARTITION + ":" + String.format("%012d", seq);
    }

    private static long parseSeq(String cursor) {
        int colon = cursor.indexOf(':');
        if (colon < 0) {
            throw new IllegalArgumentException("malformed cursor: " + cursor);
        }
        return Long.parseLong(cursor.substring(colon + 1));
    }

    // --- LiveCommentsStreamService boundary ---------------------------------
    @Override
    public String create(String ownerId, String payload) {
        return postComment(DEFAULT_STREAM, ownerId, payload).commentId;
    }

    @Override
    public Optional<String> getById(String id) {
        Comment comment = commentsById.get(id);
        return (comment == null || !comment.visible)
                ? Optional.empty() : Optional.of(comment.body);
    }

    /** Edit a comment body once per idempotency key; replays are no-ops. */
    @Override
    public synchronized void mutate(String id, String mutationPayload, String idempotencyKey) {
        if (appliedMutations.contains(idempotencyKey)) {
            return;
        }
        Comment comment = commentsById.get(id);
        if (comment != null) {
            comment.body = mutationPayload;
        }
        appliedMutations.add(idempotencyKey);
    }

    /** Moderation: hide/unhide a comment (kept in the log for audit). */
    public synchronized void setVisible(String commentId, boolean visible) {
        Comment comment = commentsById.get(commentId);
        if (comment == null) {
            throw new IllegalArgumentException("unknown comment: " + commentId);
        }
        comment.visible = visible;
    }
}
