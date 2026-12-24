package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.HashMap;

public class TailSamplerTest {

    @Test
    public void testIngestAndEvaluateNormalCase() {
        TailSampler sampler = new TailSampler(1000L, 30_000_000_000L, () -> 0L, 10);
        Span span = new Span("t1", "s1", null, "svc", "op", 0L, 2000L, new HashMap<>(), false);
        
        boolean accepted = sampler.ingest(span);
        Assertions.assertTrue(accepted);
        Assertions.assertEquals(1, sampler.bufferedSpanCount());
        
        java.util.List<Span> kept = sampler.evaluateWindow("t1");
        Assertions.assertEquals(1, kept.size());
        Assertions.assertEquals("s1", kept.get(0).getSpanId());
    }

    @Test
    public void testBoundEnforcementTriggersForcedFlush() {
        // Bound of 1 span. Ingesting 2 spans for different traces forces a flush.
        TailSampler sampler = new TailSampler(1000L, 30_000_000_000L, () -> 0L, 1);
        
        sampler.ingest(new Span("t1", "s1", null, "svc", "op", 0L, 500L, new HashMap<>(), false));
        // This second ingest triggers enforceBound()
        sampler.ingest(new Span("t2", "s2", null, "svc", "op", 0L, 500L, new HashMap<>(), false));
        
        Assertions.assertEquals(1, sampler.getForcedFlushCount());
        Assertions.assertEquals(1, sampler.bufferedSpanCount());
    }

    @Test
    public void testDuplicateIngestionRejected() {
        TailSampler sampler = new TailSampler(1000L);
        Span span = new Span("t1", "s1", null, "svc", "op", 0L, 100L, new HashMap<>(), false);
        
        boolean first = sampler.ingest(span);
        boolean second = sampler.ingest(span);
        
        Assertions.assertTrue(first);
        Assertions.assertFalse(second);
        Assertions.assertEquals(1, sampler.bufferedSpanCount());
    }
}
