import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;

/**
 * Runnable demonstration exercising all v1-basic feature flag strategies,
 * composite rule evaluation, observer notifications, and default fallbacks.
 */
public final class FeatureFlagDemo {

    public static void main(String[] args) {
        Clock fixedClock = Clock.fixed(Instant.parse("2026-01-15T10:00:00Z"), ZoneOffset.UTC);
        FeatureFlagManager.resetInstance();
        FeatureFlagManager manager = FeatureFlagManager.getInstance(fixedClock);

        System.out.println("=== Dynamic Config & Feature Flag Service (v1-basic) ===");

        // 1. Boolean flag
        manager.updateFlag("maintenance-banner", new BooleanStrategy(true));
        EvaluationContext alice = EvaluationContext.builder("alice@example.com")
                .attribute("country", "US")
                .attribute("appVersion", 2.5)
                .attribute("plan", "pro")
                .build();
        System.out.println("[Boolean] maintenance-banner -> "
                + manager.evaluate("maintenance-banner", alice, false));

        // 2. Allowlist flag
        manager.updateFlag("beta-dashboard", new AllowlistStrategy(Arrays.asList("user-42", "alice@example.com")));
        System.out.println("[Allowlist] beta-dashboard (alice) -> "
                + manager.evaluate("beta-dashboard", alice, false));
        System.out.println("[Allowlist] beta-dashboard (bob) -> "
                + manager.evaluate("beta-dashboard", new EvaluationContext("bob"), false));

        // 3. Deterministic percentage rollout (SHA-256)
        manager.updateFlag("dark-mode", new PercentageRolloutStrategy("dark-mode", 30));
        int aliceBucket = PercentageRolloutStrategy.computeBucket("dark-mode", "alice@example.com");
        System.out.println("[Percentage] dark-mode (alice, bucket=" + aliceBucket + ", 30%) -> "
                + manager.evaluate("dark-mode", alice, false));

        // 4. Rule-based flag: (country == US AND appVersion >= 2.0) AND NOT(plan == free)
        Condition rule = LogicalCondition.and(
                new StringCondition("country", StringCondition.Operator.EQUALS, "US"),
                new NumericCondition("appVersion", NumericCondition.Operator.GREATER_THAN_OR_EQUAL, 2.0),
                LogicalCondition.not(new StringCondition("plan", StringCondition.Operator.EQUALS, "free"))
        );
        manager.updateFlag("ai-assistant", new RuleBasedStrategy(rule));
        System.out.println("[Rule] ai-assistant (alice) -> "
                + manager.evaluate("ai-assistant", alice, false));

        // 5. Dynamic update + observer notification
        manager.subscribe("maintenance-banner", (key, oldFlag, newFlag) ->
                System.out.println("[Observer] " + key + " updated to v" + newFlag.getVersion()
                        + " (" + newFlag.getStrategy() + ") at " + newFlag.getUpdatedAtMillis()));
        manager.updateFlag("maintenance-banner", new BooleanStrategy(false));
        System.out.println("[Boolean after update] maintenance-banner -> "
                + manager.evaluate("maintenance-banner", alice, true));

        // 6. Unknown flag fallback
        System.out.println("[Fallback] nonexistent-flag (default=true) -> "
                + manager.evaluate("nonexistent-flag", alice, true));
    }
}
