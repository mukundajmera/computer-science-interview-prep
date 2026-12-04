import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

// Tests for the finite-state-machine v3-optimized track: parent states, rollback and post-entry notification.
class StateMachineV3Test {

    static class Ctx {
        final List<String> log = new ArrayList<>();
    }

    /** GRAND > PARENT > CHILD, plus END (terminal) and OTHER. */
    private StateMachineBuilder<Ctx, String> tree() {
        StateMachineBuilder<Ctx, String> b = new StateMachineBuilder<>();
        b.withInitialState("GRAND");
        b.withState("PARENT", false, "GRAND");
        b.withState("CHILD", false, "PARENT");
        b.withState("END", true);
        b.withState("OTHER", false);
        return b;
    }

    private StateMachine<Ctx, String> inChild(StateMachineBuilder<Ctx, String> b, Ctx ctx) {
        b.withTransition().from("GRAND").to("CHILD").on("ENTER_CHILD").create();
        StateMachine<Ctx, String> fsm = b.build();
        fsm.start(ctx, null);
        assertTrue(fsm.fire("ENTER_CHILD", ctx, null));
        assertEquals("CHILD", fsm.getCurrentState());
        return fsm;
    }

    @Test
    void childInheritsATransitionDeclaredOnItsParent() {
        StateMachineBuilder<Ctx, String> b = tree();
        b.withTransition().from("PARENT").to("END").on("ABORT").create();
        Ctx ctx = new Ctx();
        StateMachine<Ctx, String> fsm = inChild(b, ctx);
        assertTrue(fsm.fire("ABORT", ctx, null));
        assertEquals("END", fsm.getCurrentState());
        assertTrue(fsm.isTerminal());
    }

    @Test
    void transitionIsInheritedFromAGrandparent() {
        StateMachineBuilder<Ctx, String> b = tree();
        b.withTransition().from("GRAND").to("END").on("QUIT").create();
        Ctx ctx = new Ctx();
        StateMachine<Ctx, String> fsm = inChild(b, ctx);
        assertTrue(fsm.fire("QUIT", ctx, null));
        assertEquals("END", fsm.getCurrentState());
    }

    @Test
    void childsOwnTransitionWinsOverTheSameEventOnItsParent() {
        StateMachineBuilder<Ctx, String> b = tree();
        b.withTransition().from("PARENT").to("END").on("X").create();
        b.withTransition().from("CHILD").to("OTHER").on("X").create();
        Ctx ctx = new Ctx();
        StateMachine<Ctx, String> fsm = inChild(b, ctx);
        assertTrue(fsm.fire("X", ctx, null));
        assertEquals("OTHER", fsm.getCurrentState());
    }

    @Test
    void failedGuardOnTheChildFallsThroughToTheParent() {
        StateMachineBuilder<Ctx, String> b = tree();
        b.withTransition().from("CHILD").to("OTHER").on("X").withGuard((c, p) -> "child".equals(p)).create();
        b.withTransition().from("PARENT").to("END").on("X").withGuard((c, p) -> "parent".equals(p)).create();
        Ctx ctx = new Ctx();
        StateMachine<Ctx, String> fsm = inChild(b, ctx);
        assertFalse(fsm.fire("X", ctx, "nobody"));
        assertEquals("CHILD", fsm.getCurrentState());
        assertTrue(fsm.fire("X", ctx, "parent"));
        assertEquals("END", fsm.getCurrentState());
    }

    @Test
    void unmatchedEventReturnsFalseAfterWalkingEveryAncestor() {
        StateMachineBuilder<Ctx, String> b = tree();
        b.withTransition().from("PARENT").to("END").on("ABORT").create();
        Ctx ctx = new Ctx();
        StateMachine<Ctx, String> fsm = inChild(b, ctx);
        assertFalse(fsm.fire("UNKNOWN", ctx, null));
        assertEquals("CHILD", fsm.getCurrentState());
    }

    @Test
    void parentTransitionExitsTheCurrentChildNotTheParent() {
        StateMachineBuilder<Ctx, String> b = tree();
        b.withExitAction("CHILD", (c, p) -> c.log.add("exit CHILD"));
        b.withExitAction("PARENT", (c, p) -> c.log.add("exit PARENT"));
        b.withEntryAction("END", (c, p) -> c.log.add("enter END"));
        b.withTransition().from("PARENT").to("END").on("ABORT").withAction((c, p) -> c.log.add("t")).create();
        Ctx ctx = new Ctx();
        StateMachine<Ctx, String> fsm = inChild(b, ctx);
        ctx.log.clear();
        fsm.fire("ABORT", ctx, null);
        // Pinned as current behavior: only the current leaf state's exit actions run, not those of its ancestors.
        assertEquals(Arrays.asList("exit CHILD", "t", "enter END"), ctx.log);
    }

    @Test
    void listenerNamesTheChildAsSourceAndRunsAfterEntryActions() {
        StateMachineBuilder<Ctx, String> b = tree();
        b.withEntryAction("END", (c, p) -> c.log.add("enter END"));
        b.withTransition().from("PARENT").to("END").on("ABORT").create();
        Ctx ctx = new Ctx();
        AtomicReference<StateMachine<Ctx, String>> ref = new AtomicReference<>();
        b.withGlobalListener((f, t, e) -> {
            if (e.equals("ABORT")) {
                ctx.log.add("listener " + f + "->" + t + " at " + ref.get().getCurrentState());
            }
        });
        StateMachine<Ctx, String> fsm = inChild(b, ctx);
        ref.set(fsm);
        ctx.log.clear();
        fsm.fire("ABORT", ctx, null);
        // Unlike v2, the listener sees the new state and runs after the entry actions.
        assertEquals(Arrays.asList("enter END", "listener CHILD->END at END"), ctx.log);
    }

    private List<String> abortNotifications(boolean childOn, boolean parentOn) {
        StateMachineBuilder<Ctx, String> b = tree();
        b.setStateNotificationsEnabled("CHILD", childOn);
        b.setStateNotificationsEnabled("PARENT", parentOn);
        b.withTransition().from("PARENT").to("END").on("ABORT").create();
        List<String> seen = new ArrayList<>();
        b.withGlobalListener((f, t, e) -> seen.add(f + "->" + t));
        Ctx ctx = new Ctx();
        StateMachine<Ctx, String> fsm = inChild(b, ctx);
        seen.clear();
        fsm.fire("ABORT", ctx, null);
        return seen;
    }

    @Test
    void notificationFlagComesFromTheChildNotTheParent() {
        assertTrue(abortNotifications(false, true).isEmpty());
        assertEquals(Arrays.asList("CHILD->END"), abortNotifications(true, false));
    }

    @Test
    void entryActionFailureRollsBackButEarlierActionsStayDone() {
        StateMachineBuilder<Ctx, String> b = tree();
        b.withExitAction("CHILD", (c, p) -> c.log.add("exit CHILD"));
        b.withEntryAction("END", (c, p) -> { throw new IllegalStateException("entry failed"); });
        b.withTransition().from("PARENT").to("END").on("ABORT").withAction((c, p) -> c.log.add("t")).create();
        List<String> seen = new ArrayList<>();
        b.withGlobalListener((f, t, e) -> seen.add(e));
        Ctx ctx = new Ctx();
        StateMachine<Ctx, String> fsm = inChild(b, ctx);
        seen.clear();
        ctx.log.clear();
        assertThrows(IllegalStateException.class, () -> fsm.fire("ABORT", ctx, null));
        assertEquals("CHILD", fsm.getCurrentState());
        assertFalse(fsm.isTerminal());
        // Pinned as current behavior: the rollback only restores the state; exit and transition actions are not undone.
        assertEquals(Arrays.asList("exit CHILD", "t"), ctx.log);
        // The listener runs after the entry actions, so it was never told about the failed move.
        assertTrue(seen.isEmpty());
    }

    @Test
    void listenerFailureAlsoRollsBackAfterTheEntryActionsRan() {
        StateMachineBuilder<Ctx, String> b = tree();
        b.withEntryAction("END", (c, p) -> c.log.add("enter END"));
        b.withTransition().from("PARENT").to("END").on("ABORT").create();
        b.withGlobalListener((f, t, e) -> {
            if (e.equals("ABORT")) {
                throw new IllegalStateException("listener failed");
            }
        });
        Ctx ctx = new Ctx();
        StateMachine<Ctx, String> fsm = inChild(b, ctx);
        ctx.log.clear();
        assertThrows(IllegalStateException.class, () -> fsm.fire("ABORT", ctx, null));
        assertEquals("CHILD", fsm.getCurrentState());
        assertEquals(Arrays.asList("enter END"), ctx.log);
    }

    @Test
    void machineCanFireAgainAfterARolledBackFailure() {
        StateMachineBuilder<Ctx, String> b = tree();
        b.withEntryAction("END", (c, p) -> {
            if ("bad".equals(p)) {
                throw new IllegalStateException("no");
            }
        });
        b.withTransition().from("PARENT").to("END").on("ABORT").create();
        Ctx ctx = new Ctx();
        StateMachine<Ctx, String> fsm = inChild(b, ctx);
        assertThrows(IllegalStateException.class, () -> fsm.fire("ABORT", ctx, "bad"));
        assertEquals("CHILD", fsm.getCurrentState());
        assertTrue(fsm.fire("ABORT", ctx, "good"));
        assertEquals("END", fsm.getCurrentState());
    }

    @Test
    void parentStateMustAlreadyExist() {
        StateMachineBuilder<Ctx, String> b = new StateMachineBuilder<>();
        b.withInitialState("A");
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> b.withState("B", false, "MISSING"));
        assertTrue(e.getMessage().contains("MISSING"));
    }

    @Test
    void withoutAParentItBehavesLikeAFlatMachineWithPayloads() {
        StateMachineBuilder<Ctx, String> b = new StateMachineBuilder<>();
        b.withInitialState("A").withState("B", true);
        b.withEntryAction("B", (c, p) -> c.log.add("enter B " + p));
        b.withTransition().from("A").to("B").on("GO").withGuard((c, p) -> "ok".equals(p)).create();
        StateMachine<Ctx, String> fsm = b.build();
        Ctx ctx = new Ctx();
        fsm.start(ctx, null);
        assertFalse(fsm.fire("GO", ctx, "no"));
        assertTrue(fsm.fire("GO", ctx, "ok"));
        assertEquals(Arrays.asList("enter B ok"), ctx.log);
        assertFalse(fsm.fire("GO", ctx, "ok"));
    }

    @Test
    void redeclaringAStateWithAParentAddsTheParentButKeepsTheFirstTerminalFlag() {
        StateMachineBuilder<Ctx, String> b = new StateMachineBuilder<>();
        b.withInitialState("TOP").withState("LEAF", false).withState("END", true);
        b.withState("LEAF", true, "TOP");
        b.withTransition().from("TOP").to("END").on("STOP").create();
        b.withTransition().from("TOP").to("LEAF").on("DOWN").create();
        StateMachine<Ctx, String> fsm = b.build();
        Ctx ctx = new Ctx();
        fsm.start(ctx, null);
        fsm.fire("DOWN", ctx, null);
        // Pinned as current behavior: the first declaration decides the terminal flag, so LEAF is not terminal here.
        assertFalse(fsm.isTerminal());
        assertTrue(fsm.fire("STOP", ctx, null));
        assertEquals("END", fsm.getCurrentState());
    }
}
