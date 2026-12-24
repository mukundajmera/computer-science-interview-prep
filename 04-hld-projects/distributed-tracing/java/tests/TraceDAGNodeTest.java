package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.HashMap;

public class TraceDAGNodeTest {

    @Test
    public void testNodeInitialization() {
        Span span = new Span("t1", "s1", null, "svc", "op", 100, 50, new HashMap<>(), false);
        TraceDAGNode node = new TraceDAGNode(span);

        Assertions.assertEquals(100, node.getAdjustedStartNs());
        Assertions.assertEquals(150, node.getAdjustedEndNs());
        Assertions.assertEquals(0, node.getChildren().size());
    }

    @Test
    public void testAddChild() {
        Span parentSpan = new Span("t1", "p1", null, "svc", "op", 100, 100, new HashMap<>(), false);
        Span childSpan = new Span("t1", "c1", "p1", "svc", "op", 110, 20, new HashMap<>(), false);
        
        TraceDAGNode parent = new TraceDAGNode(parentSpan);
        TraceDAGNode child = new TraceDAGNode(childSpan);
        
        parent.addChild(child);
        
        Assertions.assertEquals(1, parent.getChildren().size());
        Assertions.assertEquals("c1", parent.getChildren().get(0).getSpan().getSpanId());
    }

    @Test
    public void testAdjustedTimelineUpdates() {
        Span span = new Span("t1", "s1", null, "svc", "op", 100, 50, new HashMap<>(), false);
        TraceDAGNode node = new TraceDAGNode(span);
        
        node.setAdjustedStartNs(120);
        node.setAdjustedEndNs(130);
        
        Assertions.assertEquals(120, node.getAdjustedStartNs());
        Assertions.assertEquals(130, node.getAdjustedEndNs());
    }
}
