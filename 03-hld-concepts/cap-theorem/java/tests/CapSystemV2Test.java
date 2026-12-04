import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** Tests for the v2-extended CAP simulator: the CP or AP choice is made per operation. */
public class CapSystemV2Test {
    private static Map<String, CapSystem.Mode> overrides(String operation, CapSystem.Mode mode) {
        Map<String, CapSystem.Mode> map = new HashMap<>();
        map.put(operation, mode);
        return map;
    }

    @Test
    void operationsWithoutAnOverrideUseTheDefaultMode() {
        assertEquals(CapSystem.Mode.CP, new CapSystem(CapSystem.Mode.CP, null).modeFor("anything"));
        assertEquals(CapSystem.Mode.AP, new CapSystem(CapSystem.Mode.AP, null).modeFor("anything"));
    }

    @Test
    void anOverrideWinsOverTheDefault() {
        CapSystem system = new CapSystem(CapSystem.Mode.AP, overrides("charge_card", CapSystem.Mode.CP));
        assertEquals(CapSystem.Mode.CP, system.modeFor("charge_card"));
        assertEquals(CapSystem.Mode.AP, system.modeFor("read_feed"));
        system = new CapSystem(CapSystem.Mode.CP, overrides("read_feed", CapSystem.Mode.AP));
        assertEquals(CapSystem.Mode.AP, system.modeFor("read_feed"));
        assertEquals(CapSystem.Mode.CP, system.modeFor("charge_card"));
    }

    @Test
    void duringAPartitionEachOperationFollowsItsOwnMode() {
        CapSystem system = new CapSystem(CapSystem.Mode.AP, overrides("charge_card", CapSystem.Mode.CP));
        assertEquals("REJECTED_FOR_CONSISTENCY", system.read("charge_card", true));
        assertEquals("STALE_OK", system.read("read_feed", true));
    }

    @Test
    void withoutAPartitionEveryOperationSucceeds() {
        CapSystem system = new CapSystem(CapSystem.Mode.AP, overrides("charge_card", CapSystem.Mode.CP));
        assertEquals("OK", system.read("charge_card", false));
        assertEquals("OK", system.read("read_feed", false));
    }

    @Test
    void blankOperationsAreRejected() {
        CapSystem system = new CapSystem(CapSystem.Mode.AP, null);
        for (String operation : new String[] {"", "   ", "\t\n", "\u00a0", "\u2003", String.valueOf((char) 0x85), null}) {
            assertThrows(IllegalArgumentException.class, () -> system.modeFor(operation));
            assertThrows(IllegalArgumentException.class, () -> system.read(operation, true));
        }
    }

    @Test
    void aBadDefaultOrOverrideIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new CapSystem(null, null));
        assertThrows(IllegalArgumentException.class, () -> new CapSystem(CapSystem.Mode.AP, overrides("charge_card", null)));
        assertThrows(IllegalArgumentException.class, () -> new CapSystem(CapSystem.Mode.AP, overrides(" ", CapSystem.Mode.CP)));
        assertThrows(IllegalArgumentException.class, () -> new CapSystem(CapSystem.Mode.AP, overrides(null, CapSystem.Mode.CP)));
    }

    @Test
    void changingTheCallersMapAfterwardsChangesNothing() {
        Map<String, CapSystem.Mode> map = overrides("charge_card", CapSystem.Mode.CP);
        CapSystem system = new CapSystem(CapSystem.Mode.AP, map);
        map.put("charge_card", CapSystem.Mode.AP);
        map.put("read_feed", CapSystem.Mode.CP);
        assertEquals(CapSystem.Mode.CP, system.modeFor("charge_card"));
        assertEquals(CapSystem.Mode.AP, system.modeFor("read_feed"));
    }
}
