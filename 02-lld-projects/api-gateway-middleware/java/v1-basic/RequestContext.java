import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Framework-agnostic representation of an incoming HTTP request flowing through
 * the middleware pipeline.
 *
 * <p>Headers and query parameters are stored in mutable maps backed by defensive
 * copies at construction time so downstream filters can inspect or enrich request
 * metadata without mutating caller-owned collections.
 *
 * <p>Time Complexity: O(H + Q) to construct where H is header count and Q is query
 * parameter count; O(1) average for header and query parameter lookups.
 * Space Complexity: O(H + Q).
 */
public class RequestContext {

    private final String method;
    private final String path;
    private final Map<String, String> headers;
    private final Map<String, String> queryParams;
    private String body;

    public RequestContext(String method, String path, Map<String, String> headers,
                          Map<String, String> queryParams, String body) {
        if (method == null || method.trim().isEmpty()) {
            throw new IllegalArgumentException("HTTP method must not be null or blank");
        }
        if (path == null || path.trim().isEmpty()) {
            throw new IllegalArgumentException("Request path must not be null or blank");
        }
        this.method = method.toUpperCase();
        this.path = path;
        this.headers = headers != null ? new HashMap<>(headers) : new HashMap<>();
        this.queryParams = queryParams != null ? new HashMap<>(queryParams) : new HashMap<>();
        this.body = body != null ? body : "";
    }

    public RequestContext(String method, String path, Map<String, String> headers) {
        this(method, path, headers, null, "");
    }

    public RequestContext(String path, Map<String, String> headers) {
        this("GET", path, headers, null, "");
    }

    public String getMethod() {
        return method;
    }

    public String getPath() {
        return path;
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

    public String getQueryParam(String name) {
        return queryParams.get(name);
    }

    public Map<String, String> getQueryParams() {
        return Collections.unmodifiableMap(queryParams);
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body != null ? body : "";
    }
}
