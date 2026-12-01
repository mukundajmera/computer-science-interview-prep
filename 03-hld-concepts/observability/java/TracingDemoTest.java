import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.Test;

/** Tests for the observability demo (mirrors test_tracing_demo.py). */
public class TracingDemoTest {

    @Test
    public void traceparentRoundTripW3cShape() {
        TracingDemo.SpanContext ctx = new TracingDemo.SpanContext(
                "0af7651916cd43dd8448eb211c80319c", "b7ad6b7169203331", true);
        String header = ctx.formatTraceparent();
        assertEquals("00-0af7651916cd43dd8448eb211c80319c-b7ad6b7169203331-01", header);
        TracingDemo.SpanContext parsed = TracingDemo.SpanContext.parseTraceparent(header);
        assertEquals(ctx.traceId, parsed.traceId);
        assertEquals(ctx.spanId, parsed.spanId);
        assertTrue(parsed.sampled);
        assertFalse(TracingDemo.SpanContext.parseTraceparent(
                "00-0af7651916cd43dd8448eb211c80319c-b7ad6b7169203331-00").sampled);
        assertThrows(IllegalArgumentException.class,
                () -> TracingDemo.SpanContext.parseTraceparent("garbage"));
    }

    @Test
    public void propagationAndHeadSamplingConsistency() {
        TracingDemo.IdGenerator ids = new TracingDemo.IdGenerator(0);
        TracingDemo.HeadSampler sampler = new TracingDemo.HeadSampler(10);
        TracingDemo.Service gateway = new TracingDemo.Service("gateway", ids, sampler);
        TracingDemo.Service orders = new TracingDemo.Service("orders", ids, sampler);
        // Head decision rides the header: downstream services always agree.
        String sampledId = String.format("%032x", 5);   // 5 % 100 < 10 -> sampled
        String droppedId = String.format("%032x", 50);  // 50 % 100 >= 10 -> dropped
        assertTrue(sampler.isSampled(sampledId));
        assertFalse(sampler.isSampled(droppedId));
        TracingDemo.Span root = gateway.startRequest("POST /checkout", null);
        TracingDemo.Span child = gateway.callDownstream(orders, "create-order", root);
        assertEquals(root.context.traceId, child.context.traceId);
        assertEquals(root.context.sampled, child.context.sampled);
        assertEquals(root.context.spanId, child.parentSpanId);
        assertNull(root.parentSpanId);
    }

    @Test
    public void tailSamplingKeepsErrorsAndSlowTraces() {
        TracingDemo.TailSampler tail = new TracingDemo.TailSampler(200);
        TracingDemo.IdGenerator ids = new TracingDemo.IdGenerator(0);
        TracingDemo.Service svc = new TracingDemo.Service("svc", ids, new TracingDemo.HeadSampler(100));
        TracingDemo.Span slow = svc.startRequest("slow-op", null);
        svc.finish(slow, 250);
        TracingDemo.Span fast = svc.startRequest("fast-op", null);
        svc.finish(fast, 20);
        TracingDemo.Span failing = svc.startRequest("failing-op", null);
        failing.recordError();
        svc.finish(failing, 5);
        assertTrue(tail.shouldKeep(Collections.singletonList(slow)));
        assertFalse(tail.shouldKeep(Collections.singletonList(fast)));
        assertTrue(tail.shouldKeep(Collections.singletonList(failing)));
        assertFalse(tail.shouldKeep(Arrays.asList()));
    }
}
