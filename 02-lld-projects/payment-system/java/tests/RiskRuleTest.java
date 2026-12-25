import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.HashSet;
import java.util.Arrays;

public class RiskRuleTest {

    @Test
    public void testEvaluateNormalAllowedTransaction() {
        RiskRule rule = new RiskRule();
        RiskRule.RiskDecision decision = rule.evaluate(1000, "USD", "tok_valid");
        
        Assertions.assertTrue(decision.allowed);
        Assertions.assertEquals("OK", decision.reason);
    }

    @Test
    public void testEvaluateEdgeCaseZeroAmount() {
        RiskRule rule = new RiskRule();
        RiskRule.RiskDecision decision = rule.evaluate(0, "USD", "tok_valid");
        
        Assertions.assertFalse(decision.allowed);
        Assertions.assertEquals("amount must be positive", decision.reason);
    }

    @Test
    public void testEvaluateRejectionForBlockedToken() {
        HashSet<String> blocked = new HashSet<>(Arrays.asList("bad_token"));
        RiskRule rule = new RiskRule(10000, blocked, null);
        
        RiskRule.RiskDecision decision = rule.evaluate(500, "USD", "bad_token");
        
        Assertions.assertFalse(decision.allowed);
        Assertions.assertEquals("token is blocked", decision.reason);
    }
}
