"""Tests for the finite-state-machine v2-extended track: a payload is passed to every guard and action."""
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
    return load_track("v2-extended")


def _builder(mod):
    return mod["builder"].StateMachineBuilder()


def _three_states(mod):
    b = _builder(mod)
    b.with_initial_state("START").with_state("MIDDLE", False).with_state("END", True)
    return b


def test_v2_payload_reaches_every_action_with_the_payload_of_that_call(mod):
    b = _three_states(mod)
    b.with_entry_action("START", lambda c, p: c.log.append("enter START %s" % p))
    b.with_exit_action("START", lambda c, p: c.log.append("exit START %s" % p))
    b.with_entry_action("MIDDLE", lambda c, p: c.log.append("enter MIDDLE %s" % p))
    b.with_exit_action("MIDDLE", lambda c, p: c.log.append("exit MIDDLE %s" % p))
    b.with_entry_action("END", lambda c, p: c.log.append("enter END %s" % p))
    b.with_transition().from_state("START").to_state("MIDDLE").on_event("E1") \
        .with_action(lambda c, p: c.log.append("t1 %s" % p)).create()
    b.with_transition().from_state("MIDDLE").to_state("END").on_event("E2") \
        .with_action(lambda c, p: c.log.append("t2 %s" % p)).create()
    fsm = b.build()
    ctx = Ctx()
    fsm.start(ctx, "P0")
    assert fsm.current_state == "START"
    assert fsm.fire("E1", ctx, "P1") is True
    assert fsm.fire("E2", ctx, "P2") is True
    assert fsm.current_state == "END"
    assert fsm.is_terminal is True
    assert ctx.log == ["enter START P0", "exit START P1", "t1 P1", "enter MIDDLE P1",
                       "exit MIDDLE P2", "t2 P2", "enter END P2"]


def test_v2_payload_defaults_to_none_when_omitted(mod):
    b = _three_states(mod)
    b.with_entry_action("START", lambda c, p: c.log.append(("enter", p)))
    b.with_transition().from_state("START").to_state("MIDDLE").on_event("E1") \
        .with_guard(lambda c, p: c.log.append(("guard", p)) is None) \
        .with_action(lambda c, p: c.log.append(("act", p))).create()
    fsm = b.build()
    ctx = Ctx()
    fsm.start(ctx)
    assert fsm.fire("E1", ctx) is True
    assert ctx.log == [("enter", None), ("guard", None), ("act", None)]


def test_v2_guard_decides_on_payload_and_context_together(mod):
    b = _builder(mod)
    b.with_initial_state("START").with_state("END", True)
    b.with_transition().from_state("START").to_state("END").on_event("GO") \
        .with_guard(lambda c, p: len(c.log) == 0 and p == "ALLOW").create()
    fsm = b.build()
    ctx = Ctx()
    fsm.start(ctx, None)
    assert fsm.fire("GO", ctx, "DENY") is False
    assert fsm.current_state == "START"
    ctx.log.append("blocked")
    assert fsm.fire("GO", ctx, "ALLOW") is False
    assert fsm.current_state == "START"
    ctx.log.clear()
    assert fsm.fire("GO", ctx, "ALLOW") is True
    assert fsm.current_state == "END"


def test_v2_first_declared_transition_with_a_passing_guard_wins(mod):
    b = _three_states(mod)
    b.with_transition().from_state("START").to_state("MIDDLE").on_event("GO") \
        .with_guard(lambda c, p: p == "A").create()
    b.with_transition().from_state("START").to_state("END").on_event("GO") \
        .with_guard(lambda c, p: True).create()
    fsm = b.build()
    ctx = Ctx()
    fsm.start(ctx)
    assert fsm.fire("GO", ctx, "A") is True
    assert fsm.current_state == "MIDDLE"
    fsm2 = b.build()
    fsm2.start(ctx)
    assert fsm2.fire("GO", ctx, "B") is True
    assert fsm2.current_state == "END"


def test_v2_listener_runs_before_the_state_changes_and_before_entry_actions(mod):
    b = _three_states(mod)
    b.with_entry_action("MIDDLE", lambda c, p: c.log.append("enter MIDDLE"))
    b.with_transition().from_state("START").to_state("MIDDLE").on_event("GO").create()
    holder = {}
    b.with_global_listener(lambda f, t, e: holder["ctx"].log.append(("listener", f, t, e, holder["fsm"].current_state)))
    fsm = b.build()
    ctx = Ctx()
    holder["ctx"], holder["fsm"] = ctx, fsm
    fsm.start(ctx, None)
    fsm.fire("GO", ctx, None)
    # Pinned as current behavior: in v2 the listener still sees the old state and runs before the entry action.
    assert ctx.log == [("listener", "START", "MIDDLE", "GO", "START"), "enter MIDDLE"]
    assert fsm.current_state == "MIDDLE"


def test_v2_notification_switches_global_and_per_source_state(mod):
    b = _three_states(mod)
    b.with_transition().from_state("START").to_state("MIDDLE").on_event("G1").create()
    b.with_transition().from_state("MIDDLE").to_state("END").on_event("G2").create()
    # Switching off the target state does not hide the arrival at it.
    b.set_state_notifications_enabled("MIDDLE", False)
    seen = []
    b.with_global_listener(lambda f, t, e: seen.append((f, t)))
    b.with_global_listener(lambda f, t, e: seen.append(("second", e)))
    fsm = b.build()
    ctx = Ctx()
    fsm.start(ctx, None)
    fsm.fire("G1", ctx, None)
    fsm.fire("G2", ctx, None)
    assert seen == [("START", "MIDDLE"), ("second", "G1")]

    b2 = _three_states(mod)
    b2.with_transition().from_state("START").to_state("MIDDLE").on_event("G1").create()
    b2.set_notifications_enabled(False)
    seen2 = []
    b2.with_global_listener(lambda f, t, e: seen2.append(e))
    fsm2 = b2.build()
    fsm2.start(ctx, None)
    assert fsm2.fire("G1", ctx, None) is True
    assert seen2 == []


def test_v2_has_no_rollback_when_an_entry_action_fails(mod):
    b = _three_states(mod)

    def boom(c, p):
        raise RuntimeError("entry failed")

    b.with_exit_action("START", lambda c, p: c.log.append("exit START"))
    b.with_entry_action("MIDDLE", boom)
    b.with_transition().from_state("START").to_state("MIDDLE").on_event("GO") \
        .with_action(lambda c, p: c.log.append("t")).create()
    fsm = b.build()
    ctx = Ctx()
    fsm.start(ctx, None)
    with pytest.raises(RuntimeError):
        fsm.fire("GO", ctx, None)
    # Pinned as current behavior: v2 has no rollback, so the machine stays in the target state.
    assert fsm.current_state == "MIDDLE"
    assert ctx.log == ["exit START", "t"]


def test_v2_transition_action_failure_keeps_the_source_state_after_exit_ran(mod):
    b = _three_states(mod)

    def boom(c, p):
        raise ValueError("boom")

    b.with_exit_action("START", lambda c, p: c.log.append("exit START"))
    b.with_transition().from_state("START").to_state("MIDDLE").on_event("GO").with_action(boom).create()
    fsm = b.build()
    ctx = Ctx()
    fsm.start(ctx, None)
    with pytest.raises(ValueError):
        fsm.fire("GO", ctx, None)
    assert fsm.current_state == "START"
    assert ctx.log == ["exit START"]


def test_v2_terminal_state_ignores_events_and_runs_nothing(mod):
    b = _three_states(mod)
    b.with_exit_action("END", lambda c, p: c.log.append("exit END"))
    b.with_transition().from_state("START").to_state("END").on_event("GO").create()
    b.with_transition().from_state("END").to_state("START").on_event("BACK").create()
    fsm = b.build()
    ctx = Ctx()
    fsm.start(ctx, None)
    assert fsm.fire("GO", ctx, None) is True
    assert fsm.fire("BACK", ctx, None) is False
    assert fsm.current_state == "END"
    assert ctx.log == []


def test_v2_self_transition_runs_exit_then_entry(mod):
    b = _builder(mod)
    b.with_initial_state("A")
    b.with_exit_action("A", lambda c, p: c.log.append("exit A"))
    b.with_entry_action("A", lambda c, p: c.log.append("enter A"))
    b.with_transition().from_state("A").to_state("A").on_event("LOOP").create()
    fsm = b.build()
    ctx = Ctx()
    fsm.start(ctx, None)
    assert fsm.fire("LOOP", ctx, None) is True
    assert fsm.current_state == "A"
    assert ctx.log == ["enter A", "exit A", "enter A"]


def test_v2_state_redeclaration_keeps_the_first_terminal_flag(mod):
    b = _builder(mod)
    b.with_initial_state("A").with_state("B", True).with_state("B", False)
    b.with_transition().from_state("A").to_state("B").on_event("GO").create()
    fsm = b.build()
    fsm.start(Ctx(), None)
    fsm.fire("GO", Ctx(), None)
    assert fsm.current_state == "B"
    assert fsm.is_terminal is True


def test_v2_has_no_parent_state_argument(mod):
    b = _builder(mod)
    # Pinned as current behavior: hierarchy is a v3 feature, so v2 rejects a third argument.
    with pytest.raises(TypeError):
        b.with_state("CHILD", False, "PARENT")


def test_v2_builder_validation_errors(mod):
    with pytest.raises(ValueError):
        _builder(mod).build()
    b = _builder(mod)
    b.with_initial_state("A")
    with pytest.raises(ValueError):
        b.with_exit_action("MISSING", lambda c, p: None)
    with pytest.raises(ValueError):
        b.set_state_notifications_enabled("MISSING", False)
    with pytest.raises(ValueError):
        b.with_transition().from_state("A").to_state("MISSING").on_event("E").create()
