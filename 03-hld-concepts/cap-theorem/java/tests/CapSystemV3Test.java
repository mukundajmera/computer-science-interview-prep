import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Modifier;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** Tests for the v3-optimized CAP simulator: AP reads are served stale only within a staleness bound. */
public class CapSystemV3Test {
    private final long[] now = {1000};

    private CapSystem make(long maxStalenessMs, Map<String, CapSystem.Mode> overrides, CapSystem.Mode defaultMode) {
        return new CapSystem(defaultMode, overrides, maxStalenessMs, () -> now[0]);
    }

    private CapSystem make(long maxStalenessMs) {
        return make(maxStalenessMs, null, CapSystem.Mode.AP);
    }

    private static Map<String, CapSystem.Mode> overrides(String operation, CapSystem.Mode mode) {
        Map<String, CapSystem.Mode> map = new HashMap<>();
        map.put(operation, mode);
        return map;
    }

    @Test
    void noPartitionMeansOkAndZeroStaleness() {
        CapSystem system = make(100);
        assertFalse(system.isPartitioned());
        assertEquals("OK", system.read("read_feed"));
        now[0] += 1000000;
        assertEquals(0, system.stalenessMs());
        assertEquals("OK", system.read("read_feed"));
    }

    @Test
    void anApReadIsStaleOkUpToTheBoundAndRejectedAfter() {
        CapSystem system = make(100);
        system.startPartition();
        assertTrue(system.isPartitioned());
        assertEquals("STALE_OK", system.read("read_feed"));
        now[0] += 100;
        assertEquals(100, system.stalenessMs());
        assertEquals("STALE_OK", system.read("read_feed"));
        now[0] += 1;
        assertEquals("REJECTED_STALENESS_EXCEEDED", system.read("read_feed"));
    }

    @Test
    void aCpOperationIsRejectedForConsistencyEvenWhenFresh() {
        CapSystem system = make(100, overrides("charge_card", CapSystem.Mode.CP), CapSystem.Mode.AP);
        system.startPartition();
        assertEquals("REJECTED_FOR_CONSISTENCY", system.read("charge_card"));
        now[0] += 1000000;
        assertEquals("REJECTED_FOR_CONSISTENCY", system.read("charge_card"));
    }

    @Test
    void healClearsThePartitionAndTheStaleness() {
        CapSystem system = make(100);
        system.startPartition();
        now[0] += 500;
        assertEquals("REJECTED_STALENESS_EXCEEDED", system.read("read_feed"));
        system.heal();
        assertFalse(system.isPartitioned());
        assertEquals("OK", system.read("read_feed"));
        system.startPartition();
        assertEquals(0, system.stalenessMs());
        assertEquals("STALE_OK", system.read("read_feed"));
    }

    @Test
    void aSecondStartPartitionKeepsTheFirstStartTime() {
        CapSystem system = make(100);
        system.startPartition();
        now[0] += 80;
        system.startPartition();
        now[0] += 30;
        assertEquals(110, system.stalenessMs());
        assertEquals("REJECTED_STALENESS_EXCEEDED", system.read("read_feed"));
    }

    @Test
    void aZeroBoundAllowsOnlyTheInstantThePartitionStarts() {
        CapSystem system = make(0);
        system.startPartition();
        assertEquals("STALE_OK", system.read("read_feed"));
        now[0] += 1;
        assertEquals("REJECTED_STALENESS_EXCEEDED", system.read("read_feed"));
    }

    @Test
    void badArgumentsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> make(-1));
        assertThrows(IllegalArgumentException.class, () -> new CapSystem(null, null, 100, () -> 0L));
        assertThrows(IllegalArgumentException.class, () -> new CapSystem(CapSystem.Mode.AP, null, 100, null));
        assertThrows(IllegalArgumentException.class,
                () -> make(100, overrides("charge_card", null), CapSystem.Mode.AP));
        assertThrows(IllegalArgumentException.class,
                () -> make(100, overrides(" ", CapSystem.Mode.CP), CapSystem.Mode.AP));
        CapSystem system = make(100);
        for (String operation : new String[] {"", "   ", "\t\n", "\u00a0", "\u2003", String.valueOf((char) 0x85), null}) {
            assertThrows(IllegalArgumentException.class, () -> system.read(operation));
            assertThrows(IllegalArgumentException.class, () -> system.modeFor(operation));
        }
    }

    @Test
    void overridesAndDefaultsWorkAsInV2() {
        CapSystem system = make(100, overrides("charge_card", CapSystem.Mode.CP), CapSystem.Mode.AP);
        assertEquals(CapSystem.Mode.CP, system.modeFor("charge_card"));
        assertEquals(CapSystem.Mode.AP, system.modeFor("read_feed"));
        system = make(100, overrides("read_feed", CapSystem.Mode.AP), CapSystem.Mode.CP);
        assertEquals(CapSystem.Mode.AP, system.modeFor("read_feed"));
        assertEquals(CapSystem.Mode.CP, system.modeFor("other"));
    }

    @Test
    void theShortConstructorUsesARunningClockAndAFiveSecondBound() throws Exception {
        CapSystem system = new CapSystem(CapSystem.Mode.AP, null);
        assertEquals(5000, system.maxStalenessMs());
        system.startPartition();
        assertEquals("STALE_OK", system.read("read_feed"));
        Thread.sleep(50);
        assertTrue(system.stalenessMs() >= 40 && system.stalenessMs() < 5000);
        assertEquals(250, make(250).maxStalenessMs());
    }

    @Test
    void theStatefulMethodsAreSynchronized() throws Exception {
        for (String name : new String[] {"startPartition", "heal", "stalenessMs", "isPartitioned"}) {
            assertTrue(Modifier.isSynchronized(CapSystem.class.getMethod(name).getModifiers()), name);
        }
        assertTrue(Modifier.isSynchronized(CapSystem.class.getMethod("read", String.class).getModifiers()));
    }

    @Test
    void changingTheCallersMapAfterwardsChangesNothing() {
        Map<String, CapSystem.Mode> map = overrides("charge_card", CapSystem.Mode.CP);
        CapSystem system = make(100, map, CapSystem.Mode.AP);
        map.put("charge_card", CapSystem.Mode.AP);
        map.put("read_feed", CapSystem.Mode.CP);
        assertEquals(CapSystem.Mode.CP, system.modeFor("charge_card"));
        assertEquals(CapSystem.Mode.AP, system.modeFor("read_feed"));
    }

    @Test
    void aClockThatStepsBackwardsCountsAsNoTimePassed() {
        CapSystem system = make(100);
        system.startPartition();
        now[0] -= 500;
        assertEquals(0, system.stalenessMs());
        assertEquals("STALE_OK", system.read("read_feed"));
        now[0] += 700;
        assertEquals(200, system.stalenessMs());
        assertEquals("REJECTED_STALENESS_EXCEEDED", system.read("read_feed"));
    }
}
