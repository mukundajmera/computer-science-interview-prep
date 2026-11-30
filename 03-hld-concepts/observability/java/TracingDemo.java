import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

/**
 * Runnable demo for distributed-tracing-opentelemetry.md.
 *
 * Covers the doc's concepts with deterministic stand-ins, no SDK and no
 * wall time: W3C TraceContext traceparent format/parse, span propagation
 * across services as a parent-child DAG, head-based sampling decided from
 * the trace id at the request head, and tail-based sampling that buffers a
 * completed trace and keeps it when it holds an error or breaches a
 * latency threshold.
 */
public class TracingDemo {

    public static final String TRACEPARENT_VERSION = "00";

    /** The propagation unit: trace id, span id, sampled flag. */
    public static class SpanContext {
        public final String traceId;
        public final String spanId;
        public final boolean sampled;

        public SpanContext(String traceId, String spanId, boolean sampled) {
            this.traceId = traceId;
            this.spanId = spanId;
            this.sampled = sampled;
        }

        /** W3C: version-traceid-spanid-flags (flags 01 when sampled). */
        public String formatTraceparent() {
            return TRACEPARENT_VERSION + "-" + traceId + "-" + spanId + (sampled ? "-01" : "-00");
        }

        public static SpanContext parseTraceparent(String header) {
            String[] parts = header.split("-");
            if (parts.length != 4 || !TRACEPARENT_VERSION.equals(parts[0])) {
                throw new IllegalArgumentException("not a W3C traceparent header: " + header);
            }
            if (parts[1].length() != 32 || parts[2].length() != 16) {
                throw new IllegalArgumentException("bad id lengths in traceparent: " + header);
            }
            return new SpanContext(parts[1], parts[2], "01".equals(parts[3]));
        }
    }

    /** A single operation's span within a trace DAG. */
    public static class Span {
        public final String name;
        public final SpanContext context;
        public final String parentSpanId;
        public boolean error = false;
        public long durationMs = 0;
        public boolean ended = false;

        public Span(String name, SpanContext context, String parentSpanId) {
            this.name = name;
            this.context = context;
            this.parentSpanId = parentSpanId;
        }

        public void recordError() {
            this.error = true;
        }

        public void end(long durationMs) {
            this.durationMs = durationMs;
            this.ended = true;
        }
    }

    /** Deterministic ids from a counter, so tests are reproducible. */
    public static class IdGenerator {
        private long counter;

        public IdGenerator(long seed) {
            this.counter = seed;
        }

        public String traceId() {
            counter++;
            return String.format("%032x", counter);
        }

        public String spanId() {
            counter++;
            return String.format("%016x", counter);
        }
    }

    /**
     * Decides at the request head from the trace id; the decision rides
     * downstream in the traceparent flags, so every service agrees.
     */
    public static class HeadSampler {
        private final int percent;

        public HeadSampler(int percent) {
            if (percent < 0 || percent > 100) {
                throw new IllegalArgumentException("percent must be in [0, 100]");
            }
            this.percent = percent;
        }

        public boolean isSampled(String traceId) {
            return new BigInteger(traceId, 16).mod(BigInteger.valueOf(100)).intValue() < percent;
        }
    }

    /**
     * Decides after the trace completes: keep when any span errored or
     * the trace's critical-path latency breaches the threshold.
     */
    public static class TailSampler {
        private final long latencyThresholdMs;

        public TailSampler(long latencyThresholdMs) {
            this.latencyThresholdMs = latencyThresholdMs;
        }

        public boolean shouldKeep(List<Span> spans) {
            if (spans.isEmpty()) {
                return false;
            }
            long criticalPath = 0;
            for (Span span : spans) {
                if (span.error) {
                    return true;
                }
                criticalPath = Math.max(criticalPath, span.durationMs);
            }
            return criticalPath > latencyThresholdMs;
        }
    }

    /** A microservice stand-in: continues traces from inbound headers. */
    public static class Service {
        private final String name;
        private final IdGenerator ids;
        private final HeadSampler headSampler;
        public final List<Span> finishedSpans = new ArrayList<>();

        public Service(String name, IdGenerator ids, HeadSampler headSampler) {
            this.name = name;
            this.ids = ids;
            this.headSampler = headSampler;
        }

        public Span startRequest(String operation, String traceparent) {
            if (traceparent != null) {
                SpanContext parent = SpanContext.parseTraceparent(traceparent);
                SpanContext context = new SpanContext(parent.traceId, ids.spanId(), parent.sampled);
                return new Span(operation, context, parent.spanId);
            }
            String traceId = ids.traceId();
            SpanContext context = new SpanContext(traceId, ids.spanId(), headSampler.isSampled(traceId));
            return new Span(operation, context, null);
        }

        /** Propagation: the parent's context travels in the header. */
        public Span callDownstream(Service downstream, String operation, Span parent) {
            return downstream.startRequest(operation, parent.context.formatTraceparent());
        }

        public void finish(Span span, long durationMs) {
            span.end(durationMs);
            finishedSpans.add(span);
        }
    }

    public static void main(String[] args) {
        IdGenerator ids = new IdGenerator(0);
        HeadSampler sampler = new HeadSampler(10);
        Service gateway = new Service("gateway", ids, sampler);
        Service orders = new Service("orders", ids, sampler);

        Span root = gateway.startRequest("POST /checkout", null);
        Span child = gateway.callDownstream(orders, "create-order", root);
        orders.finish(child, 120);
        gateway.finish(root, 240);

        System.out.println("traceparent seen downstream: " + root.context.formatTraceparent());
        System.out.println("child trace matches: " + child.context.traceId.equals(root.context.traceId));
        System.out.println("child parent is root: " + root.context.spanId.equals(child.parentSpanId));

        TailSampler tail = new TailSampler(200);
        List<Span> trace = new ArrayList<>();
        trace.add(root);
        trace.add(child);
        System.out.println("tail keeps slow trace: " + tail.shouldKeep(trace));

        Span child2 = gateway.callDownstream(orders, "charge-card", root);
        child2.recordError();
        orders.finish(child2, 5);
        List<Span> errorTrace = new ArrayList<>();
        errorTrace.add(child2);
        System.out.println("tail keeps error trace: " + tail.shouldKeep(errorTrace));
    }
}
