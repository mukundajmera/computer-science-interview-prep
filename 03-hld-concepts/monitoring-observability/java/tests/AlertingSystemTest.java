import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.ArrayList;
import java.util.List;

public class AlertingSystemTest {

    @Test
    public void testAlertRuleCreationAndSeverity() {
        AlertingSystem.AlertRule rule = new AlertingSystem.AlertRule(
            "TestRule", "cpu", "avg", 
            AlertingSystem.Comparator.GREATER_THAN, 90.0, 
            AlertingSystem.Severity.CRITICAL
        );

        Assertions.assertEquals("TestRule", rule.name);
        Assertions.assertEquals(AlertingSystem.Severity.CRITICAL, rule.severity);
        Assertions.assertEquals(90.0, rule.threshold);
    }

    @Test
    public void testComparatorLogicBoundary() {
        // Test GREATER_THAN logic
        Assertions.assertTrue(AlertingSystem.Comparator.GREATER_THAN.test(10.1, 10.0));
        Assertions.assertFalse(AlertingSystem.Comparator.GREATER_THAN.test(10.0, 10.0));
        
        // Test LESS_THAN logic
        Assertions.assertTrue(AlertingSystem.Comparator.LESS_THAN.test(9.9, 10.0));
        Assertions.assertFalse(AlertingSystem.Comparator.LESS_THAN.test(10.0, 10.0));
    }

    @Test
    public void testAlertMessageFormatting() {
        AlertingSystem.Alert alert = new AlertingSystem.Alert(
            "LatencyRule", 
            AlertingSystem.Severity.WARNING, 
            "latency avg: 250.00 > 200.00"
        );

        Assertions.assertEquals("LatencyRule", alert.ruleName);
        Assertions.assertEquals(AlertingSystem.Severity.WARNING, alert.severity);
        Assertions.assertEquals("latency avg: 250.00 > 200.00", alert.message);
    }
}
