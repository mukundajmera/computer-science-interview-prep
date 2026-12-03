import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Collections;
import java.util.List;

import visitor.v3.CodeMetricsVisitorDemo.*;

public class CodeMetricsV3Test {

    private FunctionDef buildFunction() {
        return new FunctionDef("handleRequest", List.of("req"), List.of(
            new Assignment("user", "req.getUser()"),
            new IfStatement("user == null",
                List.of(new CallExpression("logError", List.of("Unauthorized"))),
                List.of(new LoopStatement("while",
                    List.of(new CallExpression("eval", List.of("req.code")))))
            )
        ));
    }

    @Test
    @DisplayName("Metrics count functions, statements and complexity")
    void testMetrics() {
        MetricsVisitor metrics = new MetricsVisitor();
        buildFunction().accept(metrics);
        assertEquals(1, metrics.getFunctionCount());
        // Complexity: 1 (function) + 1 (if) + 1 (loop) = 3
        assertEquals(3, metrics.getCyclomaticComplexity());
        // Statements: assignment, if, call, loop, call = 5
        assertEquals(5, metrics.getStatementCount());
    }

    @Test
    @DisplayName("Security visitor flags only dangerous calls")
    void testSecurityAudit() {
        SecurityAuditVisitor security = new SecurityAuditVisitor();
        buildFunction().accept(security);
        assertEquals(1, security.getSecurityAlerts().size());
        assertTrue(security.getSecurityAlerts().get(0).contains("eval"));
        assertTrue(security.getSecurityAlerts().get(0).contains("req.code"));
    }

    @Test
    @DisplayName("Both if branches are traversed")
    void testBothBranchesTraversed() {
        IfStatement tree = new IfStatement("c",
            List.of(new CallExpression("exec", List.of("a"))),
            List.of(new CallExpression("system", List.of("b"))));
        SecurityAuditVisitor security = new SecurityAuditVisitor();
        tree.accept(security);
        assertEquals(2, security.getSecurityAlerts().size());
    }

    @Test
    @DisplayName("Empty function and safe code produce no alerts")
    void testEmptyFunction() {
        FunctionDef empty = new FunctionDef("noop", Collections.emptyList(), Collections.emptyList());
        MetricsVisitor metrics = new MetricsVisitor();
        SecurityAuditVisitor security = new SecurityAuditVisitor();
        empty.accept(metrics);
        empty.accept(security);
        assertEquals(1, metrics.getFunctionCount());
        assertEquals(0, metrics.getStatementCount());
        assertEquals(1, metrics.getCyclomaticComplexity());
        assertTrue(security.getSecurityAlerts().isEmpty());
    }

    @Test
    @DisplayName("Visitors over one tree do not share state")
    void testVisitorsAreIndependent() {
        MetricsVisitor first = new MetricsVisitor();
        MetricsVisitor second = new MetricsVisitor();
        FunctionDef tree = buildFunction();
        tree.accept(first);
        assertEquals(0, second.getFunctionCount());
        tree.accept(second);
        assertEquals(first.getCyclomaticComplexity(), second.getCyclomaticComplexity());
    }
}
