import java.util.HashMap;
import java.util.Map;

/**
 * A response snapshot held in the cache: status code, headers, body, and the
 * millisecond timestamp the entry was stored at.
 *
 * <p>Headers are copied on the way in and on the way out, so a caller that
 * mutates a served response cannot rewrite the cached copy.
 *
 * <p>Thread Safety: Immutable after construction.
 * Time Complexity: O(1) per accessor, O(H) to copy headers.
 * Space Complexity: O(H + B) for H headers and a body of B characters.
 */
public final class CachedResponse {

    private final int statusCode;
    private final Map<String, String> headers;
    private final String body;
    private final long storedAtMillis;

    public CachedResponse(int statusCode, Map<String, String> headers, String body,
                          long storedAtMillis) {
        this.statusCode = statusCode;
        this.headers = headers != null ? new HashMap<>(headers) : new HashMap<>();
        this.body = body != null ? body : "";
        this.storedAtMillis = storedAtMillis;
    }

    /** Snapshots a live response at the given clock reading. */
    public static CachedResponse from(ResponseContext response, long nowMillis) {
        return new CachedResponse(response.getStatusCode(), response.getHeaders(),
                response.getBody(), nowMillis);
    }

    public int getStatusCode() {
        return statusCode;
    }

    public Map<String, String> getHeaders() {
        return new HashMap<>(headers);
    }

    public String getBody() {
        return body;
    }

    public long getStoredAtMillis() {
        return storedAtMillis;
    }

    /**
     * Copies this snapshot into a live response, replacing status, body and the
     * cached headers. Other headers the caller already set are left in place.
     */
    public void copyInto(ResponseContext target) {
        target.setStatusCode(statusCode);
        for (Map.Entry<String, String> entry : headers.entrySet()) {
            target.setHeader(entry.getKey(), entry.getValue());
        }
        target.setBody(body);
    }
}
