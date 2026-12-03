"""Tests for the finite-state-machine v3-optimized track: parent states, rollback and post-entry notification."""
import importlib.util
import os
import sys

import pytest

_ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..'))
_NAMES = ["actions", "guards", "listeners", "state", "transition", "state_machine", "builder"]


class Ctx:
    def __init__(self):
        self.log = []


def load_track(folder):
    """Load one track under its bare module names (the sources import each other that way), then restore sys.modules."""
    saved = {n: sys.modules.get(n) for n in _NAMES}
    loaded = {}
    try:
        for n in _NAMES:
            path = os.path.join(_ROOT, folder, n + ".py")
            spec = importlib.util.spec_from_file_location(n, path)
            mod = importlib.util.module_from_spec(spec)
            sys.modules[n] = mod
            spec.loader.exec_module(mod)
            loaded[n] = mod
    finally:
        for n, old in saved.items():
            if old is None:
                sys.modules.pop(n, None)
            else:
                sys.modules[n] = old
    return loaded


@pytest.fixture
def mod():
    return load_track("v3-optimized")


def _builder(mod):
    return mod["builder"].StateMachineBuilder()


def _tree(mod):
    """GRAND > PARENT > CHILD, plus a separate END state."""
    b = _builder(mod)
    b.with_initial_state("GRAND")
    b.with_state("PARENT", False, "GRAND")
    b.with_state("CHILD", False, "PARENT")
    b.with_state("END", True)
    b.with_state("OTHER", False)
    return b


def _go_to_child(mod, b):
    b.with_transition().from_state("GRAND").to_state("CHILD").on_event("ENTER_CHILD").create()
    fsm = b.build()
    ctx = Ctx()
    fsm.start(ctx, None)
    assert fsm.fire("ENTER_CHILD", ctx, None) is True
    assert fsm.current_state == "CHILD"
    return fsm, ctx


def test_v3_child_inherits_a_transition_declared_on_its_parent(mod):
    b = _tree(mod)
    b.with_transition().from_state("PARENT").to_state("END").on_event("ABORT").create()
    fsm, ctx = _go_to_child(mod, b)
    assert fsm.fire("ABORT", ctx, None) is True
    assert fsm.current_state == "END"
    assert fsm.is_terminal is True


def test_v3_transition_is_inherited_from_a_grandparent(mod):
    b = _tree(mod)
    b.with_transition().from_state("GRAND").to_state("END").on_event("QUIT").create()
    fsm, ctx = _go_to_child(mod, b)
    assert fsm.fire("QUIT", ctx, None) is True
    assert fsm.current_state == "END"


def test_v3_childs_own_transition_wins_over_the_same_event_on_its_parent(mod):
    b = _tree(mod)
    b.with_transition().from_state("PARENT").to_state("END").on_event("X").create()
    b.with_transition().from_state("CHILD").to_state("OTHER").on_event("X").create()
    fsm, ctx = _go_to_child(mod, b)
    assert fsm.fire("X", ctx, None) is True
    assert fsm.current_state == "OTHER"


def test_v3_failed_guard_on_the_child_falls_through_to_the_parent(mod):
    b = _tree(mod)
    b.with_transition().from_state("CHILD").to_state("OTHER").on_event("X") \
        .with_guard(lambda c, p: p == "child").create()
    b.with_transition().from_state("PARENT").to_state("END").on_event("X") \
        .with_guard(lambda c, p: p == "parent").create()
    fsm, ctx = _go_to_child(mod, b)
    assert fsm.fire("X", ctx, "nobody") is False
    assert fsm.current_state == "CHILD"
    assert fsm.fire("X", ctx, "parent") is True
    assert fsm.current_state == "END"


def test_v3_unmatched_event_returns_false_after_walking_every_ancestor(mod):
    b = _tree(mod)
    b.with_transition().from_state("PARENT").to_state("END").on_event("ABORT").create()
    fsm, ctx = _go_to_child(mod, b)
    assert fsm.fire("UNKNOWN", ctx, None) is False
    assert fsm.current_state == "CHILD"


def test_v3_parent_transition_exits_the_current_child_not_the_parent(mod):
    b = _tree(mod)
    b.with_exit_action("CHILD", lambda c, p: c.log.append("exit CHILD"))
    b.with_exit_action("PARENT", lambda c, p: c.log.append("exit PARENT"))
    b.with_entry_action("END", lambda c, p: c.log.append("enter END"))
    b.with_transition().from_state("PARENT").to_state("END").on_event("ABORT") \
        .with_action(lambda c, p: c.log.append("t")).create()
    fsm, ctx = _go_to_child(mod, b)
    ctx.log.clear()
    fsm.fire("ABORT", ctx, None)
    # Pinned as current behavior: only the current leaf state's exit actions run, not those of its ancestors.
    assert ctx.log == ["exit CHILD", "t", "enter END"]


def test_v3_listener_names_the_child_as_source_and_runs_after_entry_actions(mod):
    b = _tree(mod)
    b.with_entry_action("END", lambda c, p: c.log.append("enter END"))
    b.with_transition().from_state("PARENT").to_state("END").on_event("ABORT").create()
    holder = {}
    b.with_global_listener(lambda f, t, e: holder["ctx"].log.append(("listener", f, t, e, holder["fsm"].current_state))
                          if e == "ABORT" else None)
    fsm, ctx = _go_to_child(mod, b)
    holder["ctx"], holder["fsm"] = ctx, fsm
    ctx.log.clear()
    fsm.fire("ABORT", ctx, None)
    # Unlike v2, the listener sees the new state and runs after the entry actions.
    assert ctx.log == ["enter END", ("listener", "CHILD", "END", "ABORT", "END")]


def test_v3_notification_flag_comes_from_the_child_not_the_parent(mod):
    def run(child_on, parent_on):
        b = _tree(mod)
        b.set_state_notifications_enabled("CHILD", child_on)
        b.set_state_notifications_enabled("PARENT", parent_on)
        b.with_transition().from_state("PARENT").to_state("END").on_event("ABORT").create()
        seen = []
        b.with_global_listener(lambda f, t, e: seen.append((f, t)))
        fsm, ctx = _go_to_child(mod, b)
        seen.clear()
        fsm.fire("ABORT", ctx, None)
        return seen

    assert run(child_on=False, parent_on=True) == []
    assert run(child_on=True, parent_on=False) == [("CHILD", "END")]


def test_v3_entry_action_failure_rolls_back_but_earlier_actions_stay_done(mod):
    b = _tree(mod)

    def boom(c, p):
        raise RuntimeError("entry failed")

    b.with_exit_action("CHILD", lambda c, p: c.log.append("exit CHILD"))
    b.with_entry_action("END", boom)
    b.with_transition().from_state("PARENT").to_state("END").on_event("ABORT") \
        .with_action(lambda c, p: c.log.append("t")).create()
    seen = []
    b.with_global_listener(lambda f, t, e: seen.append(e))
    fsm, ctx = _go_to_child(mod, b)
    seen.clear()
    ctx.log.clear()
    with pytest.raises(RuntimeError):
        fsm.fire("ABORT", ctx, None)
    assert fsm.current_state == "CHILD"
    assert fsm.is_terminal is False
    # Pinned as current behavior: the rollback only restores the state; exit and transition actions are not undone.
    assert ctx.log == ["exit CHILD", "t"]
    # The listener runs after the entry actions, so it was never told about the failed move.
    assert seen == []


def test_v3_listener_failure_also_rolls_back_after_the_entry_actions_ran(mod):
    b = _tree(mod)
    b.with_entry_action("END", lambda c, p: c.log.append("enter END"))
    b.with_transition().from_state("PARENT").to_state("END").on_event("ABORT").create()

    def bad_listener(f, t, e):
        if e == "ABORT":
            raise RuntimeError("listener failed")

    b.with_global_listener(bad_listener)
    fsm, ctx = _go_to_child(mod, b)
    ctx.log.clear()
    with pytest.raises(RuntimeError):
        fsm.fire("ABORT", ctx, None)
    assert fsm.current_state == "CHILD"
    assert ctx.log == ["enter END"]


def test_v3_machine_can_fire_again_after_a_rolled_back_failure(mod):
    b = _tree(mod)
    b.with_entry_action("END", lambda c, p: (_ for _ in ()).throw(RuntimeError("no")) if p == "bad" else None)
    b.with_transition().from_state("PARENT").to_state("END").on_event("ABORT").create()
    fsm, ctx = _go_to_child(mod, b)
    with pytest.raises(RuntimeError):
        fsm.fire("ABORT", ctx, "bad")
    assert fsm.current_state == "CHILD"
    assert fsm.fire("ABORT", ctx, "good") is True
    assert fsm.current_state == "END"


def test_v3_parent_state_must_already_exist(mod):
    b = _builder(mod)
    b.with_initial_state("A")
    with pytest.raises(ValueError) as err:
        b.with_state("B", False, "MISSING")
    assert "MISSING" in str(err.value)


def test_v3_without_a_parent_it_behaves_like_a_flat_machine_with_payloads(mod):
    b = _builder(mod)
    b.with_initial_state("A").with_state("B", True)
    b.with_entry_action("B", lambda c, p: c.log.append("enter B %s" % p))
    b.with_transition().from_state("A").to_state("B").on_event("GO") \
        .with_guard(lambda c, p: p == "ok").create()
    fsm = b.build()
    ctx = Ctx()
    fsm.start(ctx, None)
    assert fsm.fire("GO", ctx, "no") is False
    assert fsm.fire("GO", ctx, "ok") is True
    assert ctx.log == ["enter B ok"]
    assert fsm.fire("GO", ctx, "ok") is False


def test_v3_redeclaring_a_state_with_a_parent_adds_the_parent_but_keeps_other_flags(mod):
    b = _builder(mod)
    b.with_initial_state("TOP").with_state("LEAF", False).with_state("END", True)
    b.with_state("LEAF", True, "TOP")
    b.with_transition().from_state("TOP").to_state("END").on_event("STOP").create()
    b.with_transition().from_state("TOP").to_state("LEAF").on_event("DOWN").create()
    fsm = b.build()
    ctx = Ctx()
    fsm.start(ctx, None)
    fsm.fire("DOWN", ctx, None)
    # Pinned as current behavior: the first declaration decides is_terminal, so LEAF is not terminal here.
    assert fsm.is_terminal is False
    assert fsm.fire("STOP", ctx, None) is True
    assert fsm.current_state == "END"
