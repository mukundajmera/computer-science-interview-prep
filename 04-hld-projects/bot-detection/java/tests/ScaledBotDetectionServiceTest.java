import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.HashMap;
import java.util.Map;

public class ScaledBotDetectionServiceTest {

    @Test
    public void testEvaluateAccountNormalCase() {
        ScaledBotDetectionService.FeatureService fs = id -> new ScaledBotDetectionService.FeatureResult(new HashMap<>(), false);
        ScaledBotDetectionService.RulesEngine re = (id, f) -> new ScaledBotDetectionService.RuleResult(0.1, false);
        ScaledBotDetectionService.ModelService ms = (id, f) -> new ScaledBotDetectionService.ModelResult(0.2, false);
        ScaledBotDetectionService.AnomalyDetector ad = (id, f) -> 0.3;
        ScaledBotDetectionService.PolicyEngine pe = new MockPolicyEngine();
        ScaledBotDetectionService.DeferredAnalysisService das = (id, f) -> {};
        ScaledBotDetectionService.LabelStore ls = (id, l, a, h) -> {};
        ScaledBotDetectionService.MetricsService msrv = new MockMetrics();
        ScaledBotDetectionService.ActionStore as = (id, e) -> {};

        ScaledBotDetectionService service = new ScaledBotDetectionService(fs, re, ms, ad, pe, das, ls, msrv, as);
        ScaledBotDetectionService.EvaluationResult result = service.evaluateAccount("user1");

        Assertions.assertEquals(ScaledBotDetectionService.ActionType.ALLOW, result.action);
        Assertions.assertEquals(1.0, result.confidence, 0.001);
    }

    @Test
    public void testEvaluateAccountModelTimeoutEdgeCase() {
        ScaledBotDetectionService.FeatureService fs = id -> new ScaledBotDetectionService.FeatureResult(new HashMap<>(), true);
        ScaledBotDetectionService.RulesEngine re = (id, f) -> new ScaledBotDetectionService.RuleResult(0.5, true);
        ScaledBotDetectionService.ModelService ms = (id, f) -> new ScaledBotDetectionService.ModelResult(0.0, true);
        ScaledBotDetectionService.AnomalyDetector ad = (id, f) -> 0.0;
        ScaledBotDetectionService.PolicyEngine pe = new MockPolicyEngine();
        ScaledBotDetectionService.DeferredAnalysisService das = (id, f) -> {};
        ScaledBotDetectionService.LabelStore ls = (id, l, a, h) -> {};
        ScaledBotDetectionService.MetricsService msrv = new MockMetrics();
        ScaledBotDetectionService.ActionStore as = (id, e) -> {};

        ScaledBotDetectionService service = new ScaledBotDetectionService(fs, re, ms, ad, pe, das, ls, msrv, as);
        ScaledBotDetectionService.EvaluationResult result = service.evaluateAccount("user2");

        Assertions.assertEquals(0.9, result.score, 0.001);
        Assertions.assertEquals(0.3, result.confidence, 0.001);
    }

    @Test
    public void testSubmitInvestigatorLabelRejectionLogic() {
        ScaledBotDetectionService.LabelStore ls = new MockLabelStore();
        ScaledBotDetectionService.MetricsService msrv = new MockMetrics();
        ScaledBotDetectionService service = new ScaledBotDetectionService(null, null, null, null, null, null, ls, msrv, null);

        service.submitInvestigatorLabel("user3", "BOT", 0.5);
        
        Assertions.assertEquals(0.5, ((MockLabelStore) ls).lastAgreement);
        Assertions.assertEquals(true, ((MockLabelStore) ls).lastHoldback);
    }

    private static class MockPolicyEngine implements ScaledBotDetectionService.PolicyEngine {
        public ScaledBotDetectionService.PolicyDecision decideAction(double r, double c) {
            return new ScaledBotDetectionService.PolicyDecision(ScaledBotDetectionService.ActionType.ALLOW, "ok");
        }
        public String getPolicyVersion() { return "1.0"; }
    }

    private static class MockMetrics implements ScaledBotDetectionService.MetricsService {
        public void increment(String n) {}
        public void recordValue(String n, double v) {}
    }

    private static class MockLabelStore implements ScaledBotDetectionService.LabelStore {
        double lastAgreement;
        boolean lastHoldback;
        public void saveLabel(String id, String l, double a, boolean h) {
            this.lastAgreement = a;
            this.lastHoldback = h;
        }
    }
}
