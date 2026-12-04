import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

import templatemethod.v2.EtlPipelineDemo.*;

public class EtlPipelineV2Test {

    @Test
    @DisplayName("Pipeline runs the steps in order and fires the cleanup hook")
    void testStepsInOrderAndCleanupHook() {
        EtlPipeline sales = new EcommerceSalesEtl();
        assertTrue(sales.runPipeline("s3://orders", "dw://analytics"));
        List<String> log = sales.getExecutionLog();
        assertEquals("Pipeline started for s3://orders", log.get(0));
        assertEquals("Extracted 3 records", log.get(1));
        assertEquals("Transformed records", log.get(2));
        assertEquals("Loaded records to dw://analytics", log.get(log.size() - 2));
        assertTrue(log.get(log.size() - 1).contains("cleanup hook executed"));
    }

    @Test
    @DisplayName("Failed validation aborts before load and cleanup")
    void testFailedValidationAborts() {
        EtlPipeline audit = new StrictAuditLogEtl(true);
        assertFalse(audit.runPipeline("log://audit", "dw://archive"));
        List<String> log = audit.getExecutionLog();
        assertTrue(log.stream().anyMatch(l -> l.contains("Validation failed")));
        assertTrue(log.stream().noneMatch(l -> l.contains("Loaded records")));
        assertTrue(log.stream().noneMatch(l -> l.contains("cleanup hook executed")));
    }

    @Test
    @DisplayName("shouldValidate hook can skip a failing validation")
    void testShouldValidateHook() {
        EtlPipeline pipeline = new StrictAuditLogEtl(true) {
            @Override
            protected boolean shouldValidate() {
                return false;
            }
        };
        assertTrue(pipeline.runPipeline("log://a", "dw://b"));
        assertTrue(pipeline.getExecutionLog().stream().noneMatch(l -> l.contains("Validation failed")));
    }

    @Test
    @DisplayName("Default validation rejects empty data and the failure hook runs")
    void testEmptyDataAndFailureHook() {
        List<String> seen = new ArrayList<>();
        EtlPipeline empty = new EtlPipeline() {
            @Override
            protected List<String> extract(String source) {
                return new ArrayList<>();
            }

            @Override
            protected List<String> transform(List<String> data) {
                return data;
            }

            @Override
            protected void load(String destination, List<String> data) {
                fail("load must not run");
            }

            @Override
            protected void onValidationFailure(String source) {
                seen.add(source);
            }
        };
        assertFalse(empty.runPipeline("src://x", "dst://y"));
        assertEquals(List.of("src://x"), seen);
    }

    @Test
    @DisplayName("Execution log is reset on each run")
    void testLogResetsEachRun() {
        EtlPipeline sales = new EcommerceSalesEtl();
        sales.runPipeline("a", "b");
        sales.runPipeline("c", "d");
        assertEquals("Pipeline started for c", sales.getExecutionLog().get(0));
        assertEquals(1, sales.getExecutionLog().stream().filter(l -> l.startsWith("Pipeline started")).count());
    }
}
