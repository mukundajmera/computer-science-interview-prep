package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.HashMap;

public class SpanTest {

    @Test
    public void testSpanGettersReturnCorrectValues() {
        Span span = new Span("t1", "s1", "p1", "svc", "op", 100L, 50L, new HashMap<>(), false);
        
        Assertions.assertEquals("t1", span.getTraceId());
        Assertions.assertEquals("s1", span.getSpanId());
        Assertions.assertEquals(100L, span.getStartTimeNs());
        Assertions.assertEquals(50L, span.getDurationNs());
    }

    @Test
    public void testSpanEqualityBasedOnTraceAndSpanId() {
        Span span1 = new Span("t1", "s1", null, "s", "o", 0L, 0L, null, false);
        Span span2 = new Span("t1", "s1", "different", "different", "different", 99L, 99L, null, true);
        Span span3 = new Span("t2", "s1", null, "s", "o", 0L, 0L, null, false);

        Assertions.assertEquals(span1, span2, "Spans with same traceId and spanId should be equal");
        Assertions.assertNotEquals(span1, span3, "Spans with different traceId should not be equal");
    }

    @Test
    public void testSpanErrorStatus() {
        Span errorSpan = new Span("t1", "s1", null, "s", "o", 0L, 0L, null, true);
        Span normalSpan = new Span("t1", "s2", null, "s", "o", 0L, 0L, null, false);

        Assertions.assertTrue(errorSpan.isError());
        Assertions.assertFalse(normalSpan.isError());
    }
}
