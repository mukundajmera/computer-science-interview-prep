import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Framework-agnostic representation of an outgoing HTTP response produced by a
 * backend handler or short-circuiting middleware filter.
 *
 * <p>Time Complexity: O(1) average for header reads and writes.
 * Space Complexity: O(H) where H is the number of response headers.
 */
public class ResponseContext {

    private int statusCode;
    private final Map<String, String> headers;
    private String body;

    public ResponseContext() {
        this(200, new HashMap<>(), "");
    }

    public ResponseContext(int statusCode, Map<String, String> headers, String body) {
        this.statusCode = statusCode;
        this.headers = headers != null ? new HashMap<>(headers) : new HashMap<>();
        this.body = body != null ? body : "";
    }

    public int getStatusCode() {
        return statusCode;
    }

    public void setStatusCode(int statusCode) {
        this.statusCode = statusCode;
    }

    public String getHeader(String name) {
        return headers.get(name);
    }

    public void setHeader(String name, String value) {
        if (name == null) {
            throw new IllegalArgumentException("Header name must not be null");
        }
        headers.put(name, value);
    }

    public Map<String, String> getHeaders() {
        return Collections.unmodifiableMap(headers);
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body != null ? body : "";
    }
}
