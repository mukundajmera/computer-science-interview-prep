import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Tests for the v2-only features: typed alerts, rate-limit windows,
 * per-sink error isolation, and per-rule statistics (AT-095).
 * These fail on the old v2 (a copy of v1): no AlertType, no Alert history,
 * no maxAlertsPerWindow, no getRuleStats.
 */
class AlertEngineV2FeaturesTest {

    static class RecordingSink implements Sink {
        List<String> alerts = new ArrayList<>();
        @Override
        public void send(AlertRule rule, Tick tick) {
            alerts.add(rule.getRuleId() + "@" + tick.getPrice());
        }
    }

    static class FailingSink implements Sink {
        @Override
        public void send(AlertRule rule, Tick tick) {
            throw new RuntimeException("sink down");
        }
    }

    private AlertRule priceRule(String ruleId, List<Sink> sinks) {
        return new AlertRule(ruleId, "AAPL",
                new PriceCondition(100.0, Operator.GREATER_THAN),
                0, sinks);
    }

    @Test
    void typedAlertRecordedInHistory() {
        AlertEngine engine = new AlertEngine();
        RecordingSink sink = new RecordingSink();
        AlertRule rule = new AlertRule("r1", "AAPL",
                new PriceCondition(100.0, Operator.GREATER_THAN),
                0, Arrays.asList(sink),
                AlertType.PRICE_THRESHOLD, 0, 0);
        engine.addRule(rule);

        engine.processTick(new Tick("AAPL", 120.0, 100, 1000));

        List<Alert> history = engine.getAlertHistory("r1");
        assertEquals(1, history.size());
        Alert alert = history.get(0);
        assertEquals("r1-1", alert.getAlertId());
        assertEquals(AlertType.PRICE_THRESHOLD, alert.getAlertType());
        assertEquals(120.0, alert.getPrice(), 0.001);
        assertTrue(alert.message().contains("PRICE_THRESHOLD"));
    }

    @Test
    void rateLimitWindowSuppressesExcessAlerts() {
        AlertEngine engine = new AlertEngine();
        RecordingSink sink = new RecordingSink();
        AlertRule rule = new AlertRule("r1", "AAPL",
                new PriceCondition(100.0, Operator.GREATER_THAN),
                0, Arrays.asList(sink),
                AlertType.COMPOSITE, 2, 10000);
        engine.addRule(rule);

        engine.processTick(new Tick("AAPL", 120.0, 100, 1000));  // 1st: fires
        engine.processTick(new Tick("AAPL", 121.0, 100, 2000));  // 2nd: fires
        engine.processTick(new Tick("AAPL", 122.0, 100, 3000));  // 3rd: suppressed
        assertEquals(2, sink.alerts.size());

        engine.processTick(new Tick("AAPL", 123.0, 100, 13000)); // window slid: fires
        assertEquals(3, sink.alerts.size());

        RuleStats stats = engine.getRuleStats("r1");
        assertEquals(3, stats.getTriggerCount());
        assertEquals(1, stats.getSuppressedCount());
        assertEquals(13000, stats.getLastTriggerTime());
    }

    @Test
    void cooldownStillSuppressesAndCounts() {
        AlertEngine engine = new AlertEngine();
        RecordingSink sink = new RecordingSink();
        AlertRule rule = new AlertRule("r1", "AAPL",
                new PriceCondition(100.0, Operator.GREATER_THAN),
                5000, Arrays.asList(sink));
        engine.addRule(rule);

        engine.processTick(new Tick("AAPL", 120.0, 100, 1000));  // fires
        engine.processTick(new Tick("AAPL", 121.0, 100, 2000));  // inside cooldown
        engine.processTick(new Tick("AAPL", 122.0, 100, 7000));  // outside cooldown
        assertEquals(2, sink.alerts.size());
        assertEquals(1, engine.getRuleStats("r1").getSuppressedCount());
    }

    @Test
    void failingSinkDoesNotBlockOthers() {
        AlertEngine engine = new AlertEngine();
        RecordingSink goodSink = new RecordingSink();
        AlertRule rule = priceRule("r1", Arrays.asList(new FailingSink(), goodSink));
        engine.addRule(rule);

        engine.processTick(new Tick("AAPL", 120.0, 100, 1000));

        assertEquals(1, goodSink.alerts.size());
        RuleStats stats = engine.getRuleStats("r1");
        assertEquals(1, stats.getTriggerCount());
        assertEquals(1, stats.getSinkFailures());
    }

    @Test
    void defaultRuleHasCompositeTypeAndNoRateLimit() {
        AlertEngine engine = new AlertEngine();
        RecordingSink sink = new RecordingSink();
        AlertRule rule = priceRule("r1", Arrays.asList(sink));  // v1 constructor shape
        engine.addRule(rule);

        engine.processTick(new Tick("AAPL", 120.0, 100, 1000));
        assertEquals(AlertType.COMPOSITE, rule.getAlertType());
        assertEquals(AlertType.COMPOSITE, engine.getAlertHistory("r1").get(0).getAlertType());
    }
}
