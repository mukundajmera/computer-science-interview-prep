import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Market Alert Engine - V2 Extended.
 *
 * The intermediate step between v1 (inline synchronous dispatch, plain
 * cooldown) and v3 (bounded queue + worker + async sink pool):
 * - Typed alerts: every firing is recorded as an Alert with the rule's
 *   AlertType, and history is queryable per rule.
 * - Cooldown windows, upgraded: v1's per-rule cooldown plus an optional
 *   sliding rate limit (maxAlertsPerWindow over windowMs).
 * - Per-sink error isolation: a throwing sink no longer blocks the
 *   remaining sinks; failures are counted in RuleStats.
 * Dispatch is still synchronous; v3 makes ingestion and dispatch async.
 */
public class AlertEngine {
    private final Map<String, List<AlertRule>> rulesBySymbol = new ConcurrentHashMap<>();
    private final Map<String, Long> lastAlertTimes = new ConcurrentHashMap<>();
    private final Map<String, List<Alert>> alertHistory = new ConcurrentHashMap<>();
    private final Map<String, RuleStats> ruleStats = new ConcurrentHashMap<>();
    private final Map<String, List<Long>> triggerTimestamps = new ConcurrentHashMap<>();
    private long alertCounter = 0;

    private final Object cooldownLock = new Object();

    public void addRule(AlertRule rule) {
        rulesBySymbol.computeIfAbsent(rule.getSymbol(), k -> new CopyOnWriteArrayList<>()).add(rule);
    }

    public void processTick(Tick tick) {
        List<AlertRule> rules = rulesBySymbol.get(tick.getSymbol());
        if (rules == null) {
            return;
        }
        for (AlertRule rule : rules) {
            if (rule.getCondition().evaluate(tick)) {
                if (acquireDispatchSlot(rule, tick.getTimestamp())) {
                    recordAndDispatch(rule, tick);
                }
            }
        }
    }

    /** Cooldown first, then the optional sliding rate-limit window. */
    private boolean acquireDispatchSlot(AlertRule rule, long currentTime) {
        String cooldownKey = rule.getRuleId() + "-" + rule.getSymbol();
        synchronized (cooldownLock) {
            Long lastTime = lastAlertTimes.get(cooldownKey);
            if (lastTime != null && (currentTime - lastTime < rule.getCooldownMs())) {
                stats(rule).incrementSuppressedCount();
                return false;
            }
            if (rule.getMaxAlertsPerWindow() > 0) {
                List<Long> window = triggerTimestamps.computeIfAbsent(
                        rule.getRuleId(), k -> new ArrayList<>());
                long cutoff = currentTime - rule.getWindowMs();
                window.removeIf(t -> t < cutoff);
                if (window.size() >= rule.getMaxAlertsPerWindow()) {
                    stats(rule).incrementSuppressedCount();
                    return false;
                }
                window.add(currentTime);
            }
            lastAlertTimes.put(cooldownKey, currentTime);
            return true;
        }
    }

    private void recordAndDispatch(AlertRule rule, Tick tick) {
        synchronized (cooldownLock) {
            alertCounter++;
            Alert alert = new Alert(
                    rule.getRuleId() + "-" + alertCounter,
                    rule.getRuleId(),
                    tick.getSymbol(),
                    rule.getAlertType(),
                    tick.getPrice(),
                    tick.getVolume(),
                    tick.getTimestamp());
            alertHistory.computeIfAbsent(rule.getRuleId(), k -> new ArrayList<>()).add(alert);
            stats(rule).incrementTriggerCount(tick.getTimestamp());
        }
        dispatchAlert(rule, tick);
    }

    /** Each sink is isolated: one failure never blocks the others. */
    private void dispatchAlert(AlertRule rule, Tick tick) {
        for (Sink sink : rule.getSinks()) {
            try {
                sink.send(rule, tick);
            } catch (Exception e) {
                synchronized (cooldownLock) {
                    stats(rule).incrementSinkFailures();
                }
            }
        }
    }

    private RuleStats stats(AlertRule rule) {
        return ruleStats.computeIfAbsent(rule.getRuleId(), k -> new RuleStats());
    }

    // --- v2 query API -------------------------------------------------------
    public List<Alert> getAlertHistory(String ruleId) {
        synchronized (cooldownLock) {
            return new ArrayList<>(alertHistory.getOrDefault(ruleId, new ArrayList<>()));
        }
    }

    public RuleStats getRuleStats(String ruleId) {
        synchronized (cooldownLock) {
            RuleStats s = ruleStats.get(ruleId);
            return s == null ? null
                    : new RuleStats(s.getTriggerCount(), s.getSuppressedCount(),
                            s.getSinkFailures(), s.getLastTriggerTime());
        }
    }
}
