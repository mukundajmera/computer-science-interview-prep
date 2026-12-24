package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class SnowflakeIdApiTest {

    @Test
    public void testNextIdJsonFormat() {
        Clock mockClock = () -> 1000L;
        SnowflakeGenerator gen = new SnowflakeGenerator(1, 0, mockClock);
        SnowflakeIdApi api = new SnowflakeIdApi(gen);
        
        String json = api.nextIdJson();
        
        // Verify JSON structure and that it contains a string ID
        Assertions.assertTrue(json.startsWith("{\"id\":\""));
        Assertions.assertTrue(json.endsWith("\"}"));
    }

    @Test
    public void testAssertJsSafeBoundary() {
        long safeId = SnowflakeIdApi.JS_MAX_SAFE_INTEGER;
        long unsafeId = SnowflakeIdApi.JS_MAX_SAFE_INTEGER + 1;

        // Should pass for safe integer
        Assertions.assertEquals(safeId, SnowflakeIdApi.assertJsSafe(safeId));

        // Should throw for unsafe integer
        Assertions.assertThrows(SnowflakeIdApi.UnsafeIdSerializationException.class, () -> {
            SnowflakeIdApi.assertJsSafe(unsafeId);
        });
    }

    @Test
    public void testParseIdRoundTrip() {
        String idStr = "123456789012345";
        long parsed = SnowflakeIdApi.parseId(idStr);
        
        Assertions.assertEquals(123456789012345L, parsed);
        Assertions.assertEquals(idStr, Long.toString(parsed));
    }
}
