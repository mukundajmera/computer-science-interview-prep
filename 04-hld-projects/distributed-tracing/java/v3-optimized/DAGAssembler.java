package v3_optimized;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * v3-optimized distributed tracing: DAG assembly.
 *
 * No DAG changes over v2: v2's dedup-on-span_id and causal clock-skew
 * clamping already answer the assembly pitfalls, so v3 reuses the
 * algorithm as-is. The v3 optimizations live in TailSampler (bounded
 * worker memory) and Ingestion (trace_id partitioning, durable buffered
 * writer). The v2 improvements kept here:
 *
 * 1. Clock-skew adjustment (FOLLOW-UPS.md #1, PITFALLS "Forgetting Clock
 *    Skew"): child timelines are clamped into their parent's boundaries.
 *
 * 2. Deduplication of at-least-once replays: the first copy of a span_id
 *    wins.
 */
public class DAGAssembler {

    public List<TraceDAGNode> assemble(List<Span> spans) {
        Map<String, TraceDAGNode> nodeMap = new HashMap<>();
        List<Span> uniqueSpans = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();

        // Improvement #2: drop exact replays before building the tree.
        for (Span span : spans) {
            if (seenIds.add(span.getSpanId())) {
                uniqueSpans.add(span);
                nodeMap.put(span.getSpanId(), new TraceDAGNode(span));
            }
        }

        List<TraceDAGNode> roots = new ArrayList<>();
        for (Span span : uniqueSpans) {
            TraceDAGNode node = nodeMap.get(span.getSpanId());
            String parentId = span.getParentSpanId();
            // A span that names itself as parent is malformed; treat it as a
            // root so the tree can never self-loop. A missing parent is a
            // fragmented trace, also surfaced as a root for visibility.
            if (parentId == null || parentId.isEmpty()
                    || parentId.equals(span.getSpanId())
                    || !nodeMap.containsKey(parentId)) {
                roots.add(node);
            } else {
                nodeMap.get(parentId).addChild(node);
            }
        }

        // Improvement #1: causal clamping of child timelines. Recursion from
        // roots cannot cycle: every node has at most one parent, so any
        // cycle's members all have parents and none is reachable from a root.
        for (TraceDAGNode root : roots) {
            adjustClockSkew(root);
        }

        return roots;
    }

    private void adjustClockSkew(TraceDAGNode node) {
        for (TraceDAGNode child : node.getChildren()) {
            adjustClockSkew(child);
            // A child causally cannot start before its parent or end after
            // it; clamp the child's timeline into the parent's boundaries.
            child.setAdjustedStartNs(Math.min(
                    Math.max(child.getAdjustedStartNs(), node.getAdjustedStartNs()),
                    node.getAdjustedEndNs()));
            child.setAdjustedEndNs(Math.min(
                    Math.max(child.getAdjustedEndNs(), child.getAdjustedStartNs()),
                    node.getAdjustedEndNs()));
        }
    }
}
