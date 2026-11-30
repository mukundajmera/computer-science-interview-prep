import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Unified per-request context passed through the {@link FilterChain}.
 *
 * <p>Bundles the {@link RequestContext}, {@link ResponseContext}, and an
 * extensible attribute bag so filters can share per-request metadata without
 * mutating transport headers.
 *
 * <p>Time Complexity: O(1) average for attribute access.
 * Space Complexity: O(A) where A is the number of stored attributes.
 */
public class HttpContext {

    private final RequestContext request;
    private final ResponseContext response;
    private final Map<String, Object> attributes;

    public HttpContext(RequestContext request) {
        if (request == null) {
            throw new IllegalArgumentException("RequestContext must not be null");
        }
        this.request = request;
        this.response = new ResponseContext();
        this.attributes = new HashMap<>();
    }

    public RequestContext getRequest() {
        return request;
    }

    public ResponseContext getResponse() {
        return response;
    }

    public Object getAttribute(String key) {
        return attributes.get(key);
    }

    public void setAttribute(String key, Object value) {
        if (key == null) {
            throw new IllegalArgumentException("Attribute key must not be null");
        }
        attributes.put(key, value);
    }

    public Map<String, Object> getAttributes() {
        return Collections.unmodifiableMap(attributes);
    }
}
