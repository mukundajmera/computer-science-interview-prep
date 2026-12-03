import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Tests for Vending Machine v3 Optimized: Coin.getValueInCents and the
 * DispenseWorkflowPolicy composition contracts. The v3 machine core is
 * byte-identical to v1/v2 (no java transaction lock - unlike python v3)
 * and is covered by VendingMachineTest.
 */
class VendingMachineV3Test {

    @Test
    @DisplayName("getValueInCents rounds every coin to whole cents")
    void testValueInCents() {
        assertEquals(1, Coin.PENNY.getValueInCents());
        assertEquals(5, Coin.NICKEL.getValueInCents());
        assertEquals(10, Coin.DIME.getValueInCents());
        assertEquals(25, Coin.QUARTER.getValueInCents());
        assertEquals(50, Coin.HALF_DOLLAR.getValueInCents());
        assertEquals(100, Coin.DOLLAR.getValueInCents());
    }

    @Test
    @DisplayName("Workflow runs reserve, pay, move in order")
    void testWorkflowOrder() {
        List<String> calls = new ArrayList<>();
        DispenseWorkflowPolicy policy = new DispenseWorkflowPolicy(
            (machine, nextState) -> calls.add("move:" + nextState),
            machine -> calls.add("pay"),
            slot -> { calls.add("reserve"); return true; });

        assertTrue(policy.execute(new Object(), new Object()));
        assertEquals(List.of("reserve", "pay", "move:DISPENSING"), calls);
    }

    @Test
    @DisplayName("Failed reservation short-circuits payment and move")
    void testWorkflowShortCircuit() {
        List<String> calls = new ArrayList<>();
        DispenseWorkflowPolicy policy = new DispenseWorkflowPolicy(
            (machine, nextState) -> calls.add("move:" + nextState),
            machine -> calls.add("pay"),
            slot -> { calls.add("reserve"); return false; });

        assertFalse(policy.execute(new Object(), new Object()));
        // payment must not be applied and no state move happens
        assertEquals(List.of("reserve"), calls);
    }
}
