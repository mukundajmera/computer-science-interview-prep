import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.ArrayList;
import java.util.List;

public class AlertRuleTest {

    @Test
    public void testAlertRuleInitialization() {
        String ruleId = "rule-1";
        String symbol = "AAPL";
        Condition condition = new PriceCondition(150.0, Operator.GREATER_THAN);
        List<Sink> sinks = new ArrayList<>();
        
        AlertRule rule = new AlertRule(ruleId, symbol, condition, 1000L, sinks);
        
        Assertions.assertEquals(ruleId, rule.getRuleId());
        Assertions.assertEquals(symbol, rule.getSymbol());
        Assertions.assertEquals(1000L, rule.getCooldownMs());
        Assertions.assertEquals(AlertType.COMPOSITE, rule.getAlertType());
    }

    @Test
    public void testAlertRuleWithEmptySinks() {
        AlertRule rule = new AlertRule(
            "r2", "GOOG", new PriceCondition(100.0, Operator.EQUAL), 
            0L, new ArrayList<>(), AlertType.PRICE_THRESHOLD, 0, 0
        );
        
        Assertions.assertNotNull(rule.getSinks());
        Assertions.assertEquals(0, rule.getSinks().size());
        Assertions.assertEquals(0, rule.getMaxAlertsPerWindow());
    }

    @Test
    public void testAlertRuleConstructorRejectsNullSinks() {
        // The constructor performs new ArrayList<>(sinks). 
        // Passing null should throw a NullPointerException.
        Assertions.assertThrows(NullPointerException.class, () -> {
            new AlertRule("r3", "MSFT", new PriceCondition(10.0, Operator.LESS_THAN), 
                          100L, null);
        });
    }
}
