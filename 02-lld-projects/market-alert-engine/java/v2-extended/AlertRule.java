import java.util.ArrayList;
import java.util.List;

/**
 * v2 rule: v1's (id, symbol, condition, cooldown, sinks) plus an optional
 * AlertType and a sliding rate limit (maxAlertsPerWindow over windowMs).
 * The v1 constructor keeps working (COMPOSITE, unlimited).
 */
public class AlertRule {
    private final String ruleId;
    private final String symbol;
    private final Condition condition;
    private final long cooldownMs;
    private final List<Sink> sinks;
    private final AlertType alertType;
    private final int maxAlertsPerWindow;  // 0 = unlimited
    private final long windowMs;

    public AlertRule(String ruleId, String symbol, Condition condition, long cooldownMs, List<Sink> sinks) {
        this(ruleId, symbol, condition, cooldownMs, sinks, AlertType.COMPOSITE, 0, 0);
    }

    public AlertRule(String ruleId, String symbol, Condition condition, long cooldownMs,
                     List<Sink> sinks, AlertType alertType, int maxAlertsPerWindow, long windowMs) {
        this.ruleId = ruleId;
        this.symbol = symbol;
        this.condition = condition;
        this.cooldownMs = cooldownMs;
        this.sinks = new ArrayList<>(sinks);
        this.alertType = alertType;
        this.maxAlertsPerWindow = maxAlertsPerWindow;
        this.windowMs = windowMs;
    }

    public String getRuleId() { return ruleId; }
    public String getSymbol() { return symbol; }
    public Condition getCondition() { return condition; }
    public long getCooldownMs() { return cooldownMs; }
    public List<Sink> getSinks() { return sinks; }
    public AlertType getAlertType() { return alertType; }
    public int getMaxAlertsPerWindow() { return maxAlertsPerWindow; }
    public long getWindowMs() { return windowMs; }
}
