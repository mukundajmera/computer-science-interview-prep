import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * RiskRule for payment-system (v2-extended).
 */
public class RiskRule {
    public static final class RiskDecision {
        public final boolean allowed;
        public final String reason;

        public RiskDecision(boolean allowed, String reason) {
            this.allowed = allowed;
            this.reason = reason;
        }
    }

    private final long maxAmountCents;
    private final Set<String> blockedTokens;
    private final Set<String> allowedCurrencies;

    public RiskRule() {
        this(1_000_000L, new HashSet<>(), new HashSet<>(Arrays.asList("USD", "EUR", "GBP")));
    }

    public RiskRule(long maxAmountCents, Set<String> blockedTokens, Set<String> allowedCurrencies) {
        this.maxAmountCents = maxAmountCents;
        this.blockedTokens = blockedTokens != null ? new HashSet<>(blockedTokens) : new HashSet<>();
        this.allowedCurrencies = allowedCurrencies != null
                ? new HashSet<>(allowedCurrencies)
                : new HashSet<>(Arrays.asList("USD", "EUR", "GBP"));
    }

    public RiskDecision evaluate(long amountCents, String currency, String token) {
        if (amountCents <= 0) {
            return new RiskDecision(false, "amount must be positive");
        }
        if (amountCents > maxAmountCents) {
            return new RiskDecision(false, "amount exceeds risk limit");
        }
        if (currency == null || !allowedCurrencies.contains(currency.toUpperCase())) {
            return new RiskDecision(false, "unsupported currency: " + currency);
        }
        if (token != null && blockedTokens.contains(token)) {
            return new RiskDecision(false, "token is blocked");
        }
        return new RiskDecision(true, "OK");
    }

    public String describe() {
        return "RiskRule:maxAmountCents=" + maxAmountCents;
    }
}
