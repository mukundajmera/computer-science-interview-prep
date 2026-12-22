package v4_xfetch;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.function.Supplier;

public class SingleflightMutexTest {

    @Test
    void testDoCallSuccess() {
        SingleflightMutex sf = new SingleflightMutex();
        SingleflightMutex.Result res = sf.doCall("key1", () -> "value1");
        Assertions.assertEquals("value1", res.value);
        Assertions.assertFalse(res.shared);
        Assertions.assertNull(res.error);
    }

    @Test
    void testDoCallNullKey() {
        SingleflightMutex sf = new SingleflightMutex();
        // ConcurrentHashMap throws NullPointerException for null keys
        Assertions.assertThrows(NullPointerException.class, () -> sf.doCall(null, () -> "val"));
    }

    @Test
    void testDoCallException() {
        SingleflightMutex sf = new SingleflightMutex();
        RuntimeException ex = new RuntimeException("boom");
        SingleflightMutex.Result res = sf.doCall("key2", () -> { throw ex; });
        Assertions.assertNull(res.value);
        Assertions.assertEquals(ex, res.error);
        Assertions.assertFalse(res.shared);
    }
}
