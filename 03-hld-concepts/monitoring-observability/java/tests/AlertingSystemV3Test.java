import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Tests for the v3-production AlertingSystem (+ CardinalityGuard and
 * AlertWindowEvaluator). The private checkRules() and the package-private
 * nested metrics class are driven via reflection so the tests stay
 * synchronous (no sleeping on the background loop).
 */
public class AlertingSystemV3Test {

    private static void checkOnce(AlertingSystem system) throws Exception {
        Method m = AlertingSystem.class.getDeclaredMethod("checkRules");
        m.setAccessible(true);
        m.invoke(system);
    }

    private static AlertingSystem.TimeSeriesMetrics newMetrics() {
        try {
            java.lang.reflect.Constructor<AlertingSystem.TimeSeriesMetrics> c =
                    AlertingSystem.TimeSeriesMetrics.class.getDeclaredConstructor();
            c.setAccessible(true);
            return c.newInstance();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static void record(AlertingSystem.TimeSeriesMetrics metrics, String name, double value) {
        try {
            Method m = AlertingSystem.TimeSeriesMetrics.class
                    .getDeclaredMethod("record", String.class, double.class);
            m.setAccessible(true);
            m.invoke(metrics, name, value);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    public void ruleFiresWhenThresholdCrossed() throws Exception {
        AlertingSystem.TimeSeriesMetrics metrics = newMetrics();
        AlertingSystem system = new AlertingSystem(metrics);
        List<AlertingSystem.Alert> fired = new ArrayList<>();
        system.addAlertHandler(fired::add);
        system.addRule(new AlertingSystem.AlertRule("HighLatency", "latency", "avg",
                AlertingSystem.Comparator.GREATER_THAN, 100.0,
                AlertingSystem.Severity.WARNING));
        record(metrics, "latency", 50.0);
        checkOnce(system);
        assertTrue(fired.isEmpty());
        record(metrics, "latency", 250.0); // avg now 150 > 100
        checkOnce(system);
        assertEquals(1, fired.size());
        assertEquals("HighLatency", fired.get(0).ruleName);
        assertEquals(AlertingSystem.Severity.WARNING, fired.get(0).severity);
    }

    @Test
    public void countValueTypeAndLessThan() throws Exception {
        AlertingSystem.TimeSeriesMetrics metrics = newMetrics();
        AlertingSystem system = new AlertingSystem(metrics);
        List<AlertingSystem.Alert> fired = new ArrayList<>();
        system.addAlertHandler(fired::add);
        system.addRule(new AlertingSystem.AlertRule("TooQuiet", "jobs", "count",
                AlertingSystem.Comparator.LESS_THAN, 2.0,
                AlertingSystem.Severity.CRITICAL));
        checkOnce(system);
        assertEquals(1, fired.size()); // count 0 < 2
        record(metrics, "jobs", 1.0);
        record(metrics, "jobs", 1.0);
        checkOnce(system);
        assertEquals(1, fired.size()); // count 2 is not < 2
    }

    @Test
    public void maxValueTypeAndMultipleHandlers() throws Exception {
        AlertingSystem.TimeSeriesMetrics metrics = newMetrics();
        AlertingSystem system = new AlertingSystem(metrics);
        List<AlertingSystem.Alert> fired = new ArrayList<>();
        List<AlertingSystem.Alert> alsoFired = new ArrayList<>();
        system.addAlertHandler(fired::add);
        system.addAlertHandler(alsoFired::add);
        system.addRule(new AlertingSystem.AlertRule("Spike", "cpu", "max",
                AlertingSystem.Comparator.GREATER_THAN, 90.0,
                AlertingSystem.Severity.CRITICAL));
        record(metrics, "cpu", 10.0);
        record(metrics, "cpu", 95.0);
        record(metrics, "cpu", 20.0);
        checkOnce(system);
        assertEquals(1, fired.size());
        assertEquals(fired, alsoFired);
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
