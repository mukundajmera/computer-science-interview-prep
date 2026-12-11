import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Identity of a cacheable request: the HTTP method, the path, and the values of
 * the headers named in the cache's Vary-style configuration.
 *
 * <p>Two requests share a cache entry only when all three agree. Header names
 * in the configuration are matched case-insensitively and the values are read
 * from the request, so a response negotiated on {@code Accept-Language} is not
 * served to a client that asked for another language.
 *
 * <p>Thread Safety: Immutable; safe to share across threads.
 * Time Complexity: O(V) to build for V vary headers.
 * Space Complexity: O(V).
 */
public final class CacheKey {

    /** Stands in for a vary header the request did not send. */
    public static final String ABSENT = "\u0000absent";

    private final String method;
    private final String path;
    private final List<String> varyValues;

    private CacheKey(String method, String path, List<String> varyValues) {
        this.method = method;
        this.path = path;
        this.varyValues = Collections.unmodifiableList(new ArrayList<>(varyValues));
    }

    /**
     * Builds the key for a request.
     *
     * @param method      HTTP method, already upper-cased by {@link RequestContext}
     * @param path        request path
     * @param varyHeaders header names the cache varies on, in configuration order
     * @param headers     the request headers
     * @return the key
     */
    public static CacheKey of(String method, String path, List<String> varyHeaders,
                              Map<String, String> headers) {
        List<String> values = new ArrayList<>();
        if (varyHeaders != null) {
            for (String name : varyHeaders) {
                String value = headerValue(headers, name);
                values.add(value == null ? ABSENT : value);
            }
        }
        return new CacheKey(method, path, values);
    }

    private static String headerValue(Map<String, String> headers, String name) {
        if (headers == null || name == null) {
            return null;
        }
        String direct = headers.get(name);
        if (direct != null) {
            return direct;
        }
        for (Map.Entry<String, String> entry : headers.entrySet()) {
            if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(name)) {
                return entry.getValue();
            }
        }
        return null;
    }

    public String getMethod() {
        return method;
    }

    public String getPath() {
        return path;
    }

    public List<String> getVaryValues() {
        return varyValues;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof CacheKey)) {
            return false;
        }
        CacheKey that = (CacheKey) other;
        return method.equals(that.method)
                && path.equals(that.path)
                && varyValues.equals(that.varyValues);
    }

    @Override
    public int hashCode() {
        int result = method.hashCode();
        result = 31 * result + path.hashCode();
        result = 31 * result + varyValues.hashCode();
        return result;
    }

    @Override
    public String toString() {
        return method + " " + path + " vary=" + varyValues;
    }
}
