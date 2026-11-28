package v3_optimized;

/**
 * API boundary for Snowflake IDs: always string-serialized (v3 item 2).
 *
 * PITFALLS.md #4 / FOLLOW-UPS.md #2: JavaScript numbers are IEEE-754
 * doubles, exact only up to 2^53 - 1 = 9007199254740991. A Snowflake ID
 * with a realistic timestamp exceeds that by ~2^10, so returning the raw
 * 64-bit integer in a JSON response silently truncates it in every JS
 * client - and the truncated IDs collide. The boundary therefore
 * serializes the ID as a STRING, and refuses to hand out a raw number
 * that would not survive a JS round trip.
 */
public class SnowflakeIdApi {

    public static final long JS_MAX_SAFE_INTEGER = (1L << 53) - 1L;

    /** Raised when a caller asks for a raw JSON number for an ID beyond
     * the JavaScript safe-integer range. */
    public static class UnsafeIdSerializationException extends RuntimeException {
        public UnsafeIdSerializationException(String message) {
            super(message);
        }
    }

    private final SnowflakeGenerator generator;

    public SnowflakeIdApi(SnowflakeGenerator generator) {
        this.generator = generator;
    }

    public long nextId() {
        return generator.nextId();
    }

    /** The ID as a decimal string: exact in every client, JS included. */
    public String nextIdString() {
        return Long.toString(generator.nextId());
    }

    /** A JSON envelope whose id field is a string, never a number. */
    public String nextIdJson() {
        return "{\"id\":\"" + nextIdString() + "\"}";
    }

    /** Reads a string-serialized ID back (round trip, no loss). */
    public static long parseId(String serialized) {
        return Long.parseLong(serialized);
    }

    /** Guard for legacy numeric endpoints: returns the ID only when a JS
     * client can represent it exactly, else raises instead of letting the
     * client silently truncate it. */
    public static long assertJsSafe(long rawId) {
        if (rawId > JS_MAX_SAFE_INTEGER) {
            throw new UnsafeIdSerializationException(
                    "ID " + rawId + " exceeds the JS safe-integer range ("
                            + JS_MAX_SAFE_INTEGER + "); serialize as a string");
        }
        return rawId;
    }
}
