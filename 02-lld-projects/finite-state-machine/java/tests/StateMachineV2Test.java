import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

// Tests for the finite-state-machine v2-extended track: a payload is passed to every guard and action.
class StateMachineV2Test {

    static class Ctx {
        final List<String> log = new ArrayList<>();
    }

    private StateMachineBuilder<Ctx, String> threeStates() {
        StateMachineBuilder<Ctx, String> b = new StateMachineBuilder<>();
        b.withInitialState("START").withState("MIDDLE", false).withState("END", true);
        return b;
    }

    @Test
    void payloadReachesEveryActionWithThePayloadOfThatCall() {
        StateMachineBuilder<Ctx, String> b = threeStates();
        b.withEntryAction("START", (c, p) -> c.log.add("enter START " + p));
        b.withExitAction("START", (c, p) -> c.log.add("exit START " + p));
        b.withEntryAction("MIDDLE", (c, p) -> c.log.add("enter MIDDLE " + p));
        b.withExitAction("MIDDLE", (c, p) -> c.log.add("exit MIDDLE " + p));
        b.withEntryAction("END", (c, p) -> c.log.add("enter END " + p));
        b.withTransition().from("START").to("MIDDLE").on("E1").withAction((c, p) -> c.log.add("t1 " + p)).create();
        b.withTransition().from("MIDDLE").to("END").on("E2").withAction((c, p) -> c.log.add("t2 " + p)).create();
        StateMachine<Ctx, String> fsm = b.build();
        Ctx ctx = new Ctx();
        assertEquals("START", fsm.getCurrentState());
        fsm.start(ctx, "P0");
        assertTrue(fsm.fire("E1", ctx, "P1"));
        assertTrue(fsm.fire("E2", ctx, "P2"));
        assertEquals("END", fsm.getCurrentState());
        assertTrue(fsm.isTerminal());
        assertEquals(Arrays.asList("enter START P0", "exit START P1", "t1 P1", "enter MIDDLE P1",
                "exit MIDDLE P2", "t2 P2", "enter END P2"), ctx.log);
    }

    @Test
    void guardDecidesOnPayloadAndContextTogether() {
        StateMachineBuilder<Ctx, String> b = new StateMachineBuilder<>();
        b.withInitialState("START").withState("END", true);
        b.withTransition().from("START").to("END").on("GO")
                .withGuard((c, p) -> c.log.isEmpty() && "ALLOW".equals(p)).create();
        StateMachine<Ctx, String> fsm = b.build();
        Ctx ctx = new Ctx();
        fsm.start(ctx, null);
        assertFalse(fsm.fire("GO", ctx, "DENY"));
        assertEquals("START", fsm.getCurrentState());
        ctx.log.add("blocked");
        assertFalse(fsm.fire("GO", ctx, "ALLOW"));
        assertEquals("START", fsm.getCurrentState());
        ctx.log.clear();
        assertTrue(fsm.fire("GO", ctx, "ALLOW"));
        assertEquals("END", fsm.getCurrentState());
    }

    @Test
    void firstDeclaredTransitionWithAPassingGuardWins() {
        StateMachineBuilder<Ctx, String> b = threeStates();
        b.withTransition().from("START").to("MIDDLE").on("GO").withGuard((c, p) -> "A".equals(p)).create();
        b.withTransition().from("START").to("END").on("GO").withGuard((c, p) -> true).create();
        Ctx ctx = new Ctx();
        StateMachine<Ctx, String> first = b.build();
        first.start(ctx, null);
        assertTrue(first.fire("GO", ctx, "A"));
        assertEquals("MIDDLE", first.getCurrentState());
        StateMachine<Ctx, String> second = b.build();
        second.start(ctx, null);
        assertTrue(second.fire("GO", ctx, "B"));
        assertEquals("END", second.getCurrentState());
    }

    @Test
    void listenerRunsBeforeTheStateChangesAndBeforeEntryActions() {
        StateMachineBuilder<Ctx, String> b = threeStates();
        b.withEntryAction("MIDDLE", (c, p) -> c.log.add("enter MIDDLE"));
        b.withTransition().from("START").to("MIDDLE").on("GO").create();
        Ctx ctx = new Ctx();
        AtomicReference<StateMachine<Ctx, String>> ref = new AtomicReference<>();
        b.withGlobalListener((from, to, event) ->
                ctx.log.add("listener " + from + "->" + to + " " + event + " at " + ref.get().getCurrentState()));
        StateMachine<Ctx, String> fsm = b.build();
        ref.set(fsm);
        fsm.start(ctx, null);
        fsm.fire("GO", ctx, null);
        // Pinned as current behavior: in v2 the listener still sees the old state and runs before the entry action.
        assertEquals(Arrays.asList("listener START->MIDDLE GO at START", "enter MIDDLE"), ctx.log);
        assertEquals("MIDDLE", fsm.getCurrentState());
    }

    @Test
    void notificationSwitchesWorkGloballyAndPerSourceState() {
        StateMachineBuilder<Ctx, String> b = threeStates();
        b.withTransition().from("START").to("MIDDLE").on("G1").create();
        b.withTransition().from("MIDDLE").to("END").on("G2").create();
        // Switching off the target state does not hide the arrival at it.
        b.setStateNotificationsEnabled("MIDDLE", false);
        List<String> seen = new ArrayList<>();
        b.withGlobalListener((f, t, e) -> seen.add(f + "->" + t));
        b.withGlobalListener((f, t, e) -> seen.add("second " + e));
        StateMachine<Ctx, String> fsm = b.build();
        Ctx ctx = new Ctx();
        fsm.start(ctx, null);
        fsm.fire("G1", ctx, null);
        fsm.fire("G2", ctx, null);
        assertEquals(Arrays.asList("START->MIDDLE", "second G1"), seen);

        StateMachineBuilder<Ctx, String> b2 = threeStates();
        b2.withTransition().from("START").to("MIDDLE").on("G1").create();
        b2.setNotificationsEnabled(false);
        List<String> seen2 = new ArrayList<>();
        b2.withGlobalListener((f, t, e) -> seen2.add(e));
        StateMachine<Ctx, String> fsm2 = b2.build();
        fsm2.start(ctx, null);
        assertTrue(fsm2.fire("G1", ctx, null));
        assertTrue(seen2.isEmpty());
    }

    @Test
    void noRollbackWhenAnEntryActionFails() {
        StateMachineBuilder<Ctx, String> b = threeStates();
        b.withExitAction("START", (c, p) -> c.log.add("exit START"));
        b.withEntryAction("MIDDLE", (c, p) -> { throw new IllegalStateException("entry failed"); });
        b.withTransition().from("START").to("MIDDLE").on("GO").withAction((c, p) -> c.log.add("t")).create();
        StateMachine<Ctx, String> fsm = b.build();
        Ctx ctx = new Ctx();
        fsm.start(ctx, null);
        assertThrows(IllegalStateException.class, () -> fsm.fire("GO", ctx, null));
        // Pinned as current behavior: v2 has no rollback, so the machine stays in the target state.
        assertEquals("MIDDLE", fsm.getCurrentState());
        assertEquals(Arrays.asList("exit START", "t"), ctx.log);
    }

    @Test
    void transitionActionFailureKeepsTheSourceStateAfterExitRan() {
        StateMachineBuilder<Ctx, String> b = threeStates();
        b.withExitAction("START", (c, p) -> c.log.add("exit START"));
        b.withTransition().from("START").to("MIDDLE").on("GO")
                .withAction((c, p) -> { throw new IllegalArgumentException("boom"); }).create();
        StateMachine<Ctx, String> fsm = b.build();
        Ctx ctx = new Ctx();
        fsm.start(ctx, null);
        assertThrows(IllegalArgumentException.class, () -> fsm.fire("GO", ctx, null));
        assertEquals("START", fsm.getCurrentState());
        assertEquals(Arrays.asList("exit START"), ctx.log);
    }

    @Test
    void terminalStateIgnoresEventsAndRunsNothing() {
        StateMachineBuilder<Ctx, String> b = threeStates();
        b.withExitAction("END", (c, p) -> c.log.add("exit END"));
        b.withTransition().from("START").to("END").on("GO").create();
        b.withTransition().from("END").to("START").on("BACK").create();
        StateMachine<Ctx, String> fsm = b.build();
        Ctx ctx = new Ctx();
        fsm.start(ctx, null);
        assertTrue(fsm.fire("GO", ctx, null));
        assertFalse(fsm.fire("BACK", ctx, null));
        assertEquals("END", fsm.getCurrentState());
        assertTrue(ctx.log.isEmpty());
    }

    @Test
    void stateWithNoDeclaredTransitionsReturnsFalse() {
        StateMachineBuilder<Ctx, String> b = threeStates();
        StateMachine<Ctx, String> fsm = b.build();
        Ctx ctx = new Ctx();
        fsm.start(ctx, null);
        assertFalse(fsm.fire("ANY", ctx, null));
        assertEquals("START", fsm.getCurrentState());
    }

    @Test
    void selfTransitionRunsExitThenEntry() {
        StateMachineBuilder<Ctx, String> b = new StateMachineBuilder<>();
        b.withInitialState("A");
        b.withExitAction("A", (c, p) -> c.log.add("exit A"));
        b.withEntryAction("A", (c, p) -> c.log.add("enter A"));
        b.withTransition().from("A").to("A").on("LOOP").create();
        StateMachine<Ctx, String> fsm = b.build();
        Ctx ctx = new Ctx();
        fsm.start(ctx, null);
        assertTrue(fsm.fire("LOOP", ctx, null));
        assertEquals("A", fsm.getCurrentState());
        assertEquals(Arrays.asList("enter A", "exit A", "enter A"), ctx.log);
    }

    @Test
    void redeclaringAStateKeepsTheFirstTerminalFlag() {
        StateMachineBuilder<Ctx, String> b = new StateMachineBuilder<>();
        b.withInitialState("A").withState("B", true).withState("B", false);
        b.withTransition().from("A").to("B").on("GO").create();
        StateMachine<Ctx, String> fsm = b.build();
        Ctx ctx = new Ctx();
        fsm.start(ctx, null);
        fsm.fire("GO", ctx, null);
        assertEquals("B", fsm.getCurrentState());
        assertTrue(fsm.isTerminal());
    }

    @Test
    void builderValidationErrors() {
        assertThrows(IllegalStateException.class, () -> new StateMachineBuilder<Ctx, String>().build());
        StateMachineBuilder<Ctx, String> b = new StateMachineBuilder<>();
        b.withInitialState("A");
        assertThrows(IllegalArgumentException.class, () -> b.withExitAction("MISSING", (c, p) -> { }));
        assertThrows(IllegalArgumentException.class, () -> b.setStateNotificationsEnabled("MISSING", false));
        assertThrows(IllegalStateException.class, () -> b.withTransition().from("A").on("E").create());
        assertThrows(IllegalArgumentException.class, () -> b.withTransition().from("A").to("MISSING").on("E").create());
    }
}
