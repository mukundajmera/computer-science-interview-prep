package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.ArrayList;
import java.util.List;

public class DAGAssemblerTest {

    @Test
    public void testAssembleNormalTrace() {
        DAGAssembler assembler = new DAGAssembler();
        List<Span> spans = new ArrayList<>();
        spans.add(new Span("t1", "s1", null, "svc", "op", 100, 50, null, false));
        spans.add(new Span("t1", "s2", "s1", "svc", "op", 110, 20, null, false));

        List<TraceDAGNode> roots = assembler.assemble(spans);

        Assertions.assertEquals(1, roots.size());
        Assertions.assertEquals("s1", roots.get(0).getSpan().getSpanId());
        Assertions.assertEquals(1, roots.get(0).getChildren().size());
        Assertions.assertEquals("s2", roots.get(0).getChildren().get(0).getSpan().getSpanId());
    }

    @Test
    public void testAssembleEmptyInput() {
        DAGAssembler assembler = new DAGAssembler();
        List<Span> spans = new ArrayList<>();

        List<TraceDAGNode> roots = assembler.assemble(spans);

        Assertions.assertEquals(0, roots.size());
    }

    @Test
    public void testAssembleDeduplication() {
        DAGAssembler assembler = new DAGAssembler();
        List<Span> spans = new ArrayList<>();
        // Two spans with same ID
        spans.add(new Span("t1", "s1", null, "svc", "op", 100, 50, null, false));
        spans.add(new Span("t1", "s1", null, "svc", "op", 200, 50, null, false));

        List<TraceDAGNode> roots = assembler.assemble(spans);

        // Should only result in one root due to dedup
        Assertions.assertEquals(1, roots.size());
        Assertions.assertEquals(100, roots.get(0).getAdjustedStartNs());
    }
}
