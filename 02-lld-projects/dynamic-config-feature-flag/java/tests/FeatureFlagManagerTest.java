import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit and concurrency tests for dynamic-config-feature-flag v1-basic.
 */
public class FeatureFlagManagerTest {

    private MutableClock fakeClock;
    private FeatureFlagManager manager;

    private static final class MutableClock extends Clock {
        private final AtomicLong epochMillis;

        MutableClock(long initialMillis) {
            this.epochMillis = new AtomicLong(initialMillis);
        }

        void advanceMillis(long delta) {
            epochMillis.addAndGet(delta);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return Instant.ofEpochMilli(epochMillis.get());
        }
    }

    @BeforeEach
    void setUp() {
        FeatureFlagManager.resetInstance();
        fakeClock = new MutableClock(1_700_000_000_000L);
        manager = FeatureFlagManager.getInstance(fakeClock);
    }

    @AfterEach
    void tearDown() {
        FeatureFlagManager.resetInstance();
    }

    @Test
    void testBooleanFlagOnAndOff() {
        EvaluationContext ctx = new EvaluationContext("user-1");
        manager.updateFlag("kill-switch", new BooleanStrategy(true));
        assertTrue(manager.evaluate("kill-switch", ctx, false));

        manager.updateFlag("kill-switch", new BooleanStrategy(false));
        assertFalse(manager.evaluate("kill-switch", ctx, true));
    }

    @Test
    void testAllowlistHitAndMiss() {
        manager.updateFlag("beta-ui", new AllowlistStrategy(Arrays.asList("user-1", "user-42")));

        assertTrue(manager.evaluate("beta-ui", new EvaluationContext("user-42"), false));
        assertFalse(manager.evaluate("beta-ui", new EvaluationContext("user-99"), true));
    }

    @Test
    void testAllowlistMissingUserIdReturnsDefault() {
        manager.updateFlag("beta-ui", new AllowlistStrategy(Collections.singletonList("user-1")));

        assertTrue(manager.evaluate("beta-ui", new EvaluationContext(null), true));
        assertFalse(manager.evaluate("beta-ui", null, false));
    }

    @Test
    void testPercentageRolloutFixedSha256TestVectors() {
        assertEquals(83, PercentageRolloutStrategy.computeBucket("new-checkout", "user-1"));
        assertEquals(0, PercentageRolloutStrategy.computeBucket("new-checkout", "user-42"));
        assertEquals(29, PercentageRolloutStrategy.computeBucket("dark-mode", "alice@example.com"));
        assertEquals(60, PercentageRolloutStrategy.computeBucket("search-v2", "user-999"));
    }

    @Test
    void testPercentageRolloutStabilityAndBoundaries() {
        manager.updateFlag("dark-mode", new PercentageRolloutStrategy("dark-mode", 30));
        EvaluationContext alice = new EvaluationContext("alice@example.com"); // bucket 29

        for (int i = 0; i < 50; i++) {
            assertTrue(manager.evaluate("dark-mode", alice, false));
        }

        // At 29%, bucket 29 is excluded (strictly less than)
        manager.updateFlag("dark-mode", new PercentageRolloutStrategy("dark-mode", 29));
        assertFalse(manager.evaluate("dark-mode", alice, true));

        // 0% disables even bucket 0; 100% enables all buckets
        manager.updateFlag("new-checkout", new PercentageRolloutStrategy("new-checkout", 0));
        assertFalse(manager.evaluate("new-checkout", new EvaluationContext("user-42"), true));

        manager.updateFlag("new-checkout", new PercentageRolloutStrategy("new-checkout", 100));
        assertTrue(manager.evaluate("new-checkout", new EvaluationContext("user-1"), false));
    }

    @Test
    void testPercentageRolloutDistributionOver1000SyntheticUsers() {
        manager.updateFlag("gradual-search", new PercentageRolloutStrategy("gradual-search", 30));
        int enabledCount = 0;
        for (int i = 0; i < 1000; i++) {
            if (manager.evaluate("gradual-search", new EvaluationContext("synthetic-user-" + i), false)) {
                enabledCount++;
            }
        }
        assertTrue(enabledCount >= 240 && enabledCount <= 360,
                "Expected ~300 enabled users out of 1000, got " + enabledCount);
    }

    @Test
    void testPercentageRolloutInvalidBoundsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new PercentageRolloutStrategy("flag", -1));
        assertThrows(IllegalArgumentException.class, () -> new PercentageRolloutStrategy("flag", 101));
    }

    @Test
    void testRuleEvaluationNestedAndOrNot() {
        // ((country == US OR country IN [CA, UK]) AND appVersion >= 2.0) AND NOT(tier == blocked)
        Condition regionRule = LogicalCondition.or(
                new StringCondition("country", StringCondition.Operator.EQUALS, "US"),
                new StringCondition("country", StringCondition.Operator.IN, Arrays.asList("CA", "UK"))
        );
        Condition versionRule = new NumericCondition(
                "appVersion", NumericCondition.Operator.GREATER_THAN_OR_EQUAL, 2.0);
        Condition notBlocked = LogicalCondition.not(
                new StringCondition("tier", StringCondition.Operator.EQUALS, "blocked"));
        Condition composite = LogicalCondition.and(regionRule, versionRule, notBlocked);

        manager.updateFlag("smart-feed", new RuleBasedStrategy(composite));

        EvaluationContext matchingUs = EvaluationContext.builder("u1")
                .attribute("country", "US")
                .attribute("appVersion", 2.1)
                .attribute("tier", "standard")
                .build();
        EvaluationContext matchingUk = EvaluationContext.builder("u2")
                .attribute("country", "UK")
                .attribute("appVersion", 2.0)
                .attribute("tier", "pro")
                .build();
        EvaluationContext blockedUser = EvaluationContext.builder("u3")
                .attribute("country", "US")
                .attribute("appVersion", 3.0)
                .attribute("tier", "blocked")
                .build();
        EvaluationContext oldVersion = EvaluationContext.builder("u4")
                .attribute("country", "CA")
                .attribute("appVersion", 1.9)
                .attribute("tier", "pro")
                .build();
        EvaluationContext wrongCountry = EvaluationContext.builder("u5")
                .attribute("country", "DE")
                .attribute("appVersion", 3.0)
                .attribute("tier", "pro")
                .build();

        assertTrue(manager.evaluate("smart-feed", matchingUs, false));
        assertTrue(manager.evaluate("smart-feed", matchingUk, false));
        assertFalse(manager.evaluate("smart-feed", blockedUser, true));
        assertFalse(manager.evaluate("smart-feed", oldVersion, true));
        assertFalse(manager.evaluate("smart-feed", wrongCountry, true));
    }

    @Test
    void testRuleStringRegexAndMissingAttributeHandling() {
        Condition rule = LogicalCondition.and(
                new StringCondition("email", StringCondition.Operator.MATCHES_REGEX, "^.+@example\\.com$"),
                new NumericCondition("age", NumericCondition.Operator.LESS_THAN, 65)
        );
        manager.updateFlag("internal-preview", new RuleBasedStrategy(rule));

        EvaluationContext valid = EvaluationContext.builder("u1")
                .attribute("email", "dev@example.com")
                .attribute("age", 30)
                .build();
        EvaluationContext missingAge = EvaluationContext.builder("u2")
                .attribute("email", "dev@example.com")
                .build();

        assertTrue(manager.evaluate("internal-preview", valid, false));
        assertFalse(manager.evaluate("internal-preview", missingAge, true));
        assertTrue(manager.evaluate("internal-preview", null, true));
    }

    @Test
    void testUnknownFlagReturnsCallerDefault() {
        EvaluationContext ctx = new EvaluationContext("user-1");
        assertTrue(manager.evaluate("does-not-exist", ctx, true));
        assertFalse(manager.evaluate("does-not-exist", ctx, false));
        assertTrue(manager.evaluate(null, ctx, true));
    }

    @Test
    void testUpdateNotifiesObserversAndUsesInjectableClock() {
        List<String> events = new ArrayList<>();
        FlagObserver observer = (flagKey, oldFlag, newFlag) ->
                events.add(flagKey + ":v" + newFlag.getVersion() + "@" + newFlag.getUpdatedAtMillis());

        manager.subscribe("promo-banner", observer);
        manager.updateFlag("promo-banner", new BooleanStrategy(false));

        fakeClock.advanceMillis(5_000L);
        // Identical strategy should not fire duplicate notification
        manager.updateFlag("promo-banner", new BooleanStrategy(false));

        fakeClock.advanceMillis(10_000L);
        manager.updateFlag("promo-banner", new BooleanStrategy(true));

        assertEquals(2, events.size());
        assertEquals("promo-banner:v1@1700000000000", events.get(0));
        assertEquals("promo-banner:v2@1700000015000", events.get(1));

        // Unsubscribe stops further notifications
        manager.unsubscribe("promo-banner", observer);
        manager.updateFlag("promo-banner", new BooleanStrategy(false));
        assertEquals(2, events.size());
    }

    @Test
    void testConcurrentUpdatesAndReadsAcrossEightThreads() throws Exception {
        manager.updateFlag("hot-flag", new BooleanStrategy(false));
        AtomicInteger notifications = new AtomicInteger();
        manager.subscribe("hot-flag", (key, oldFlag, newFlag) -> notifications.incrementAndGet());

        int threadCount = 8;
        ExecutorService pool = Executors.newFixedThreadPool(threadCount);
        CountDownLatch startGate = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();

        try {
            // 2 writer threads alternating flag states, 6 reader threads evaluating concurrently
            for (int t = 0; t < threadCount; t++) {
                final int threadId = t;
                Callable<Void> task = () -> {
                    startGate.await();
                    if (threadId < 2) {
                        for (int i = 0; i < 100; i++) {
                            boolean enabled = ((i + threadId) % 2) == 0;
                            manager.updateFlag("hot-flag", new BooleanStrategy(enabled));
                        }
                    } else {
                        EvaluationContext ctx = new EvaluationContext("reader-" + threadId);
                        for (int i = 0; i < 300; i++) {
                            manager.evaluate("hot-flag", ctx, false);
                        }
                    }
                    return null;
                };
                futures.add(pool.submit(task));
            }

            startGate.countDown();
            for (Future<?> future : futures) {
                future.get(1, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }

        assertNotNull(manager.getFlag("hot-flag"));
        assertTrue(notifications.get() > 0);
    }

    @Test
    void testSingletonIdentityAndResetInstance() {
        FeatureFlagManager first = FeatureFlagManager.getInstance();
        first.updateFlag("temp-flag", new BooleanStrategy(true));
        assertSame(first, FeatureFlagManager.getInstance());
        assertTrue(FeatureFlagManager.getInstance().evaluate("temp-flag", new EvaluationContext("u1"), false));

        FeatureFlagManager.resetInstance();
        FeatureFlagManager second = FeatureFlagManager.getInstance(fakeClock);
        assertNotSame(first, second);
        assertFalse(second.evaluate("temp-flag", new EvaluationContext("u1"), false));
    }
}
