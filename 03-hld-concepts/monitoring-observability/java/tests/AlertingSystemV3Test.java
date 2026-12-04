import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Tests for the v3-production AlertingSystem (+ CardinalityGuard and
 * AlertWindowEvaluator). The nested metrics class and its record method
 * are package-private in the same (unnamed) package, so tests use them
 * directly; only the private checkRules() is driven via reflection so the
 * tests stay synchronous (no sleeping on the background loop).
 * CardinalityGuard and AlertWindowEvaluator are standalone classes - they
 * are not wired into AlertingSystem - and are tested directly.
 */
public class AlertingSystemV3Test {

    private static void checkOnce(AlertingSystem system) throws Exception {
        Method m = AlertingSystem.class.getDeclaredMethod("checkRules");
        m.setAccessible(true);
        m.invoke(system);
    }

    @Test
    public void ruleFiresWhenThresholdCrossed() throws Exception {
        AlertingSystem.TimeSeriesMetrics metrics = new AlertingSystem.TimeSeriesMetrics();
        AlertingSystem system = new AlertingSystem(metrics);
        List<AlertingSystem.Alert> fired = new ArrayList<>();
        system.addAlertHandler(fired::add);
        system.addRule(new AlertingSystem.AlertRule("HighLatency", "latency", "avg",
                AlertingSystem.Comparator.GREATER_THAN, 100.0,
                AlertingSystem.Severity.WARNING));
        metrics.record("latency", 50.0);
        checkOnce(system);
        assertTrue(fired.isEmpty());
        metrics.record("latency", 250.0); // avg now 150 > 100
        checkOnce(system);
        assertEquals(1, fired.size());
        assertEquals("HighLatency", fired.get(0).ruleName);
        assertEquals(AlertingSystem.Severity.WARNING, fired.get(0).severity);
        assertTrue(fired.get(0).message.contains("latency"), fired.get(0).message);
    }

    @Test
    public void countValueTypeAndLessThan() throws Exception {
        AlertingSystem.TimeSeriesMetrics metrics = new AlertingSystem.TimeSeriesMetrics();
        AlertingSystem system = new AlertingSystem(metrics);
        List<AlertingSystem.Alert> fired = new ArrayList<>();
        system.addAlertHandler(fired::add);
        system.addRule(new AlertingSystem.AlertRule("TooQuiet", "jobs", "count",
                AlertingSystem.Comparator.LESS_THAN, 2.0,
                AlertingSystem.Severity.CRITICAL));
        checkOnce(system);
        assertEquals(1, fired.size()); // count 0 < 2
        metrics.record("jobs", 1.0);
        metrics.record("jobs", 1.0);
        checkOnce(system);
        assertEquals(1, fired.size()); // count 2 is not < 2
    }

    @Test
    public void maxValueTypeAndMultipleHandlers() throws Exception {
        AlertingSystem.TimeSeriesMetrics metrics = new AlertingSystem.TimeSeriesMetrics();
        AlertingSystem system = new AlertingSystem(metrics);
        List<AlertingSystem.Alert> fired = new ArrayList<>();
        List<AlertingSystem.Alert> alsoFired = new ArrayList<>();
        system.addAlertHandler(fired::add);
        system.addAlertHandler(alsoFired::add);
        system.addRule(new AlertingSystem.AlertRule("Spike", "cpu", "max",
                AlertingSystem.Comparator.GREATER_THAN, 90.0,
                AlertingSystem.Severity.CRITICAL));
        metrics.record("cpu", 10.0);
        metrics.record("cpu", 95.0);
        metrics.record("cpu", 20.0);
        checkOnce(system);
        assertEquals(1, fired.size());
        assertEquals(fired, alsoFired);
    }

    @Test
    public void greaterThanBoundaryDoesNotFireAtExactThreshold() throws Exception {
        AlertingSystem.TimeSeriesMetrics metrics = new AlertingSystem.TimeSeriesMetrics();
        AlertingSystem system = new AlertingSystem(metrics);
        List<AlertingSystem.Alert> fired = new ArrayList<>();
        system.addAlertHandler(fired::add);
        system.addRule(new AlertingSystem.AlertRule("Boundary", "latency", "avg",
                AlertingSystem.Comparator.GREATER_THAN, 100.0,
                AlertingSystem.Severity.WARNING));
        metrics.record("latency", 100.0);
        checkOnce(system);
        assertTrue(fired.isEmpty()); // avg 100.0 is not > 100.0
    }

    @Test
    public void p99ValueTypeUsesP99NotAvg() throws Exception {
        AlertingSystem.TimeSeriesMetrics metrics = new AlertingSystem.TimeSeriesMetrics();
        AlertingSystem system = new AlertingSystem(metrics);
        List<AlertingSystem.Alert> fired = new ArrayList<>();
        system.addAlertHandler(fired::add);
        system.addRule(new AlertingSystem.AlertRule("TailLatency", "latency", "p99",
                AlertingSystem.Comparator.GREATER_THAN, 99.5,
                AlertingSystem.Severity.WARNING));
        for (int v = 1; v <= 100; v++) {
            metrics.record("latency", v);
        }
        checkOnce(system);
        // p99 = sorted[99] = 100 > 99.5 fires; the avg (50.5) or an
        // off-by-one p99 index (99) would both stay silent.
        assertEquals(1, fired.size());
        assertTrue(fired.get(0).message.contains("p99"), fired.get(0).message);
    }

    @Test
    public void unknownValueTypeFallsBackToAvg() throws Exception {
        // Pinned as current behavior: an unrecognized value_type silently
        // falls back to avg (the switch default in getValueForType).
        AlertingSystem.TimeSeriesMetrics metrics = new AlertingSystem.TimeSeriesMetrics();
        AlertingSystem system = new AlertingSystem(metrics);
        List<AlertingSystem.Alert> fired = new ArrayList<>();
        system.addAlertHandler(fired::add);
        system.addRule(new AlertingSystem.AlertRule("BogusHigh", "latency", "bogus",
                AlertingSystem.Comparator.GREATER_THAN, 50.0,
                AlertingSystem.Severity.INFO));
        system.addRule(new AlertingSystem.AlertRule("BogusLow", "latency", "bogus",
                AlertingSystem.Comparator.GREATER_THAN, 30.0,
                AlertingSystem.Severity.INFO));
        metrics.record("latency", 10.0); // avg 32.5, max/p99 100, count 4
        metrics.record("latency", 10.0);
        metrics.record("latency", 10.0);
        metrics.record("latency", 100.0);
        checkOnce(system);
        // avg 32.5 crosses only the 30.0 rule. A max/p99 fallback would
        // fire both rules; a zero fallback would fire neither.
        assertEquals(1, fired.size());
        assertEquals("BogusLow", fired.get(0).ruleName);
    }

    @Test
    public void noDedupOrForDurationRefiresEachCheck() throws Exception {
        // Pinned as current behavior: there is no for-duration or dedup
        // suppression - every check whose condition holds fires a fresh
        // alert.
        AlertingSystem.TimeSeriesMetrics metrics = new AlertingSystem.TimeSeriesMetrics();
        AlertingSystem system = new AlertingSystem(metrics);
        List<AlertingSystem.Alert> fired = new ArrayList<>();
        system.addAlertHandler(fired::add);
        system.addRule(new AlertingSystem.AlertRule("High", "latency", "avg",
                AlertingSystem.Comparator.GREATER_THAN, 100.0,
                AlertingSystem.Severity.WARNING));
        metrics.record("latency", 200.0);
        checkOnce(system);
        checkOnce(system);
        assertEquals(2, fired.size());
        assertEquals("High", fired.get(0).ruleName);
        assertEquals("High", fired.get(1).ruleName);
    }

    @Test
    public void alertWindowEvaluatorAndCardinalityGuard() {
        AlertWindowEvaluator evaluator = new AlertWindowEvaluator();
        assertTrue(evaluator.shouldFire(150.0, 100.0));
        assertFalse(evaluator.shouldFire(100.0, 100.0)); // strict >

        CardinalityGuard guard = new CardinalityGuard(2);
        assertTrue(guard.accept("a"));
        assertTrue(guard.accept("b"));
        assertFalse(guard.accept("c")); // cap reached
        assertTrue(guard.accept("a")); // known series always accepted
        assertFalse(guard.accept("d"));
    }
}
