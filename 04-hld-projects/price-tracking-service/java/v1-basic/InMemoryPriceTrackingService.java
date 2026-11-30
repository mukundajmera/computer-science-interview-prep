import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.LongSupplier;

/**
 * In-memory v1 core for price tracking: watch rules, a per-product price
 * history store, threshold evaluation on every recorded price, and
 * notification dedupe with re-arm hysteresis.
 *
 * Semantics (same as the Python v1):
 * - A rule fires when the latest price is at or below its target.
 * - Dedupe: a rule notifies at most once per crossing; it re-arms only
 *   after the price recovers strictly above the target (no alert spam
 *   while the price sits below the threshold).
 * - History is an append-only per-product log; every recorded price is
 *   evaluated against all rules watching that product.
 *
 * Boundary mapping (public interface names kept): create(ownerId, payload)
 * creates a disabled watch (target 0) for product payload; mutate(id,
 * payload, key) sets the target price in cents, idempotent per key;
 * getById(id) returns the rule summary.
 */
public final class InMemoryPriceTrackingService implements PriceTrackingPlatformService {
    private final Map<String, WatchRule> rules = new HashMap<>();
    private final Map<String, List<WatchRule>> rulesByProduct = new HashMap<>();
    private final Map<String, List<PricePoint>> historyByProduct = new HashMap<>();
    private final List<Notification> notifications = new ArrayList<>();
    private final java.util.Set<String> appliedMutations = new java.util.HashSet<>();
    private final LongSupplier clockMs;

    public InMemoryPriceTrackingService() {
        this(System::currentTimeMillis);
    }

    public InMemoryPriceTrackingService(LongSupplier clockMs) {
        this.clockMs = clockMs;
    }

    // --- real API -------------------------------------------------------------
    public synchronized WatchRule addWatch(String userId, String productId, long targetPriceCents) {
        if (targetPriceCents < 0) {
            throw new IllegalArgumentException("target price must be >= 0");
        }
        WatchRule rule = new WatchRule(UUID.randomUUID().toString(), userId, productId,
                targetPriceCents);
        rules.put(rule.ruleId, rule);
        rulesByProduct.computeIfAbsent(productId, k -> new ArrayList<>()).add(rule);
        return rule;
    }

    /**
     * Record a price observation, then evaluate every rule on the product.
     * Returns the notifications fired by this observation.
     */
    public synchronized List<Notification> recordPrice(String productId, long priceCents) {
        if (priceCents < 0) {
            throw new IllegalArgumentException("price must be >= 0");
        }
        long now = clockMs.getAsLong();
        historyByProduct.computeIfAbsent(productId, k -> new ArrayList<>())
                .add(new PricePoint(productId, priceCents, Instant.ofEpochMilli(now)));

        List<Notification> fired = new ArrayList<>();
        for (WatchRule rule : rulesByProduct.getOrDefault(productId, List.of())) {
            if (rule.targetPriceCents <= 0) {
                continue;  // disabled rule
            }
            if (priceCents <= rule.targetPriceCents) {
                if (!rule.notified) {
                    rule.notified = true;
                    Notification notification = new Notification(
                            UUID.randomUUID().toString(), rule.ruleId, rule.userId,
                            productId, priceCents, rule.targetPriceCents,
                            Instant.ofEpochMilli(now));
                    notifications.add(notification);
                    fired.add(notification);
                }
            } else {
                rule.notified = false;  // recovered above target: re-arm
            }
        }
        return fired;
    }

    public synchronized Optional<PricePoint> latestPrice(String productId) {
        List<PricePoint> history = historyByProduct.get(productId);
        if (history == null || history.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(history.get(history.size() - 1));
    }

    /** Price history for a product, oldest first, capped at limit. */
    public synchronized List<PricePoint> priceHistory(String productId, int limit) {
        List<PricePoint> history = historyByProduct.getOrDefault(productId, List.of());
        int from = Math.max(0, history.size() - Math.max(limit, 0));
        return new ArrayList<>(history.subList(from, history.size()));
    }

    /** All notifications fired so far, oldest first. */
    public synchronized List<Notification> notifications() {
        return new ArrayList<>(notifications);
    }

    public synchronized Optional<WatchRule> getRule(String ruleId) {
        return Optional.ofNullable(rules.get(ruleId));
    }

    // --- PriceTrackingPlatformService boundary --------------------------------
    @Override
    public String create(String ownerId, String payload) {
        return addWatch(ownerId, payload, 0).ruleId;  // disabled until a target is set
    }

    @Override
    public synchronized Optional<String> getById(String id) {
        WatchRule rule = rules.get(id);
        return rule == null ? Optional.empty() : Optional.of(rule.summary());
    }

    /** Set a rule's target price (cents) once per idempotency key. */
    @Override
    public synchronized void mutate(String id, String mutationPayload, String idempotencyKey) {
        if (appliedMutations.contains(idempotencyKey)) {
            return;
        }
        WatchRule rule = rules.get(id);
        if (rule != null) {
            rule.targetPriceCents = Long.parseLong(mutationPayload.trim());
            rule.notified = false;
        }
        appliedMutations.add(idempotencyKey);
    }
}
