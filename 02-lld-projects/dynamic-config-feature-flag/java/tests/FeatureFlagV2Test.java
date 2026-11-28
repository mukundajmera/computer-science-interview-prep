import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Tests for the v2-extended Java track of dynamic-config-feature-flag. */
public class FeatureFlagV2Test {

    private static EvaluationContext ctx(String userId, Map<String, Object> attrs) {
        return new EvaluationContext(userId, attrs);
    }

    private static final class Recorder implements FlagObserver {
        final List<Object[]> events = new ArrayList<>();

        @Override
        public void onUpdate(String flagKey, FeatureFlag oldFlag, FeatureFlag newFlag) {
            events.add(new Object[]{flagKey, oldFlag, newFlag});
        }
    }

    @BeforeEach
    void resetSingleton() {
        FeatureFlagManager.resetInstance();
    }

    // ---------- item 1: sticky percentage rollout ----------

    @Test
    void stickyUserIdWinsOverAttributes() {
        StickyPercentageRolloutStrategy s = new StickyPercentageRolloutStrategy("flag", 50);
        EvaluationContext c = ctx("u1", Map.of("deviceId", "d1", "sessionId", "s1"));
        assertEquals("u1", s.resolveIdentifier(c));
    }

    @Test
    void stickyFallsBackToDeviceThenSession() {
        StickyPercentageRolloutStrategy s = new StickyPercentageRolloutStrategy("flag", 50);
        assertEquals("d1", s.resolveIdentifier(ctx(null, Map.of("deviceId", "d1", "sessionId", "s1"))));
        assertEquals("s1", s.resolveIdentifier(ctx(null, Map.of("sessionId", "s1"))));
        assertNull(s.resolveIdentifier(ctx(null, Map.of())));
        assertNull(s.resolveIdentifier(null));
    }

    @Test
    void stickySameIdentifierSameDecision() {
        StickyPercentageRolloutStrategy s = new StickyPercentageRolloutStrategy("flag", 50);
        Boolean first = s.evaluate(ctx("u1", Map.of()));
        for (int i = 0; i < 20; i++) {
            assertEquals(first, s.evaluate(ctx("u1", Map.of())));
        }
    }

    @Test
    void stickyBucketMatchesV1PercentageFormula() {
        for (String ident : new String[]{"u1", "device-9", "session-xyz"}) {
            for (int p : new int[]{0, 1, 25, 50, 75, 99, 100}) {
                Boolean expected = new PercentageRolloutStrategy("flag", p)
                        .evaluate(ctx(ident, Map.of()));
                Boolean actual = new StickyPercentageRolloutStrategy("flag", p)
                        .evaluate(ctx(ident, Map.of()));
                assertEquals(expected, actual, "ident=" + ident + " p=" + p);
            }
        }
    }

    @Test
    void stickyZeroAndHundredPercent() {
        assertEquals(Boolean.FALSE,
                new StickyPercentageRolloutStrategy("f", 0).evaluate(ctx("u1", Map.of())));
        assertEquals(Boolean.TRUE,
                new StickyPercentageRolloutStrategy("f", 100).evaluate(ctx("u1", Map.of())));
    }

    @Test
    void stickyAnonymousReturnsNullForDefaultFallback() {
        assertNull(new StickyPercentageRolloutStrategy("f", 50).evaluate(ctx(null, Map.of())));
        // Identifier resolution comes before the 0/100 extremes (Python parity).
        assertNull(new StickyPercentageRolloutStrategy("f", 0).evaluate(ctx(null, Map.of())));
        assertNull(new StickyPercentageRolloutStrategy("f", 100).evaluate(ctx(null, Map.of())));
    }

    // ---------- item 2: telemetry + lifecycle metadata ----------

    @Test
    void telemetryCountsOutcomes() {
        Clock clock = Clock.fixed(Instant.ofEpochMilli(1000), ZoneOffset.UTC);
        InstrumentedFeatureFlagManager m =
                new InstrumentedFeatureFlagManager(FeatureFlagManager.getInstance(), clock);
        m.updateFlag("on", new BooleanStrategy(true));
        m.updateFlag("off", new BooleanStrategy(false));
        m.evaluate("on", null, false);
        m.evaluate("off", null, true);
        m.evaluate("missing", null, true);

        InstrumentedFeatureFlagManager.FlagEvaluationStats on = m.stats("on");
        assertEquals(1, on.getEvaluations());
        assertEquals(1, on.getEnabledCount());
        assertEquals(0, on.getDisabledCount());
        assertEquals(0, on.getDefaultCount());
        assertEquals(1000L, on.getLastEvaluatedMillis());

        InstrumentedFeatureFlagManager.FlagEvaluationStats off = m.stats("off");
        assertEquals(1, off.getEvaluations());
        assertEquals(0, off.getEnabledCount());
        assertEquals(1, off.getDisabledCount());

        InstrumentedFeatureFlagManager.FlagEvaluationStats missing = m.stats("missing");
        assertEquals(1, missing.getEvaluations());
        assertEquals(1, missing.getDefaultCount());
    }

    @Test
    void telemetryStaleFlags() {
        InstrumentedFeatureFlagManager m =
                new InstrumentedFeatureFlagManager(FeatureFlagManager.getInstance(), Clock.systemUTC());
        m.updateFlag("always-on", new BooleanStrategy(true));
        m.updateFlag("always-off", new BooleanStrategy(false));
        m.updateFlag("flip", new BooleanStrategy(true));
        for (int i = 0; i < 5; i++) {
            m.evaluate("always-on", null, false);
            m.evaluate("always-off", null, true);
        }
        m.evaluate("flip", null, false);
        assertEquals(List.of("always-off", "always-on"), m.staleFlags(5));
        assertEquals(List.of(), m.staleFlags(6));
    }

    @Test
    void telemetryExpiredFlags() {
        Clock clock = Clock.fixed(Instant.ofEpochMilli(5000), ZoneOffset.UTC);
        InstrumentedFeatureFlagManager m =
                new InstrumentedFeatureFlagManager(FeatureFlagManager.getInstance(), clock);
        m.setMetadata("a", "team-a", 4000L);  // past
        m.setMetadata("b", "team-b", 6000L);  // future
        m.setMetadata("c", "team-c", null);   // no expiry
        assertEquals(List.of("a"), m.expiredFlags());
        assertEquals("team-b", m.metadata("b").getOwner());
        assertEquals(List.of("a", "b"), m.expiredFlags(7000L));
    }

    // ---------- item 3: central store + sync ----------

    @Test
    void syncPropagatesPublishAndRemove() {
        CentralConfigurationStore central = new CentralConfigurationStore();
        SyncedFeatureFlagManager a = new SyncedFeatureFlagManager(central);
        SyncedFeatureFlagManager b = new SyncedFeatureFlagManager(central);
        Recorder rec = new Recorder();
        b.subscribe("flag", rec);

        central.publish("flag", new BooleanStrategy(true));
        assertEquals(1, a.sync());
        assertTrue(a.evaluate("flag", null, false));
        assertEquals(1, b.sync());  // b pulls the same change on demand
        assertTrue(b.evaluate("flag", null, false));
        assertEquals(1, b.getWatermark());

        assertTrue(central.remove("flag"));
        assertEquals(1, a.sync());
        assertFalse(a.evaluate("flag", null, false));  // removal propagated
        assertEquals(1, b.sync());  // the removal arrives in order
        assertEquals(2, b.getWatermark());
        assertNull(b.getFlag("flag"));
        // b's observer saw the add, then the removal (newFlag null).
        assertEquals(2, rec.events.size());
        assertNotNull(rec.events.get(0)[2]);
        assertNotNull(rec.events.get(1)[1]);
        assertNull(rec.events.get(1)[2]);
    }

    @Test
    void syncWatermarkSkipsAlreadyApplied() {
        CentralConfigurationStore central = new CentralConfigurationStore();
        SyncedFeatureFlagManager a = new SyncedFeatureFlagManager(central);
        a.publish("one", new BooleanStrategy(true));
        a.publish("two", new BooleanStrategy(false));
        assertEquals(0, a.sync());  // publish() already synced locally
        assertEquals(2, central.currentSequence());

        SyncedFeatureFlagManager other = new SyncedFeatureFlagManager(central);
        assertEquals(2, other.sync());
        assertTrue(other.evaluate("one", null, false));
        assertFalse(other.evaluate("two", null, true));
        assertEquals(2, central.changesSince(1).get(0).getSequence());
    }

    @Test
    void centralRemoveAbsentIsFalseAndNotLogged() {
        CentralConfigurationStore central = new CentralConfigurationStore();
        assertFalse(central.remove("nope"));
        assertEquals(0, central.currentSequence());
        assertTrue(central.changesSince(0).isEmpty());
    }

    /** Round-1 review: an existing flag whose strategy returns null
     * (anonymous user on a percentage rollout) is a default fallback,
     * not an enabled/disabled outcome. */
    @Test
    void telemetryStrategyFallbackCountsAsDefault() {
        InstrumentedFeatureFlagManager m =
                new InstrumentedFeatureFlagManager(FeatureFlagManager.getInstance(), Clock.systemUTC());
        m.updateFlag("pct", new PercentageRolloutStrategy("pct", 100));
        assertTrue(m.evaluate("pct", null, true));  // anonymous -> default true
        InstrumentedFeatureFlagManager.FlagEvaluationStats s = m.stats("pct");
        assertEquals(1, s.getEvaluations());
        assertEquals(0, s.getEnabledCount());
        assertEquals(0, s.getDisabledCount());
        assertEquals(1, s.getDefaultCount());
        for (int i = 0; i < 4; i++) {
            m.evaluate("pct", null, false);
        }
        assertEquals(List.of(), m.staleFlags(5));  // defaults disqualify it
    }

    /** Round-1 review: the change log can never disagree with the
     * central store's final state, even under concurrent writers. */
    @Test
    void centralConcurrentWritesConvergeForSyncedReplicas() throws Exception {
        CentralConfigurationStore central = new CentralConfigurationStore();
        Runnable worker = () -> {
            for (int i = 0; i < 100; i++) {
                central.publish("x", new BooleanStrategy(i % 2 == 0));
                if (i % 7 == 0) {
                    central.remove("x");
                }
            }
        };
        Thread[] threads = new Thread[4];
        for (int n = 0; n < 4; n++) {
            threads[n] = new Thread(worker);
            threads[n].start();
        }
        for (Thread t : threads) {
            t.join();
        }

        SyncedFeatureFlagManager replica = new SyncedFeatureFlagManager(central);
        replica.sync();
        assertEquals(central.currentSequence(), replica.getWatermark());
        FeatureFlag centralFlag = central.getFlag("x");
        FeatureFlag localFlag = replica.getFlag("x");
        if (centralFlag == null) {
            assertNull(localFlag);
        } else {
            assertNotNull(localFlag);
            assertEquals(centralFlag.getKey(), localFlag.getKey());
            assertEquals(centralFlag.getStrategy(), localFlag.getStrategy());
        }
    }
}
