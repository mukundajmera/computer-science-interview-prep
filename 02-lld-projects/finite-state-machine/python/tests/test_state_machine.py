"""Tests for the finite-state-machine v1-basic track (no payload, no hierarchy, no rollback)."""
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
    return load_track("v1-basic")


def _builder(mod):
    return mod["builder"].StateMachineBuilder()


def test_v1_actions_run_in_exit_transition_entry_order(mod):
    b = _builder(mod)
    b.with_initial_state("START").with_state("MIDDLE", False).with_state("END", True)
    b.with_entry_action("START", lambda c: c.log.append("enter START"))
    b.with_exit_action("START", lambda c: c.log.append("exit START"))
    b.with_entry_action("MIDDLE", lambda c: c.log.append("enter MIDDLE"))
    b.with_exit_action("MIDDLE", lambda c: c.log.append("exit MIDDLE"))
    b.with_entry_action("END", lambda c: c.log.append("enter END"))
    b.with_transition().from_state("START").to_state("MIDDLE").on_event("E1") \
        .with_action(lambda c: c.log.append("t START->MIDDLE")).create()
    b.with_transition().from_state("MIDDLE").to_state("END").on_event("E2") \
        .with_action(lambda c: c.log.append("t MIDDLE->END")).create()
    fsm = b.build()
    ctx = Ctx()
    assert fsm.current_state == "START"
    fsm.start(ctx)
    assert fsm.fire("E1", ctx) is True
    assert fsm.current_state == "MIDDLE"
    assert fsm.fire("E2", ctx) is True
    assert fsm.current_state == "END"
    assert fsm.is_terminal is True
    assert ctx.log == ["enter START", "exit START", "t START->MIDDLE", "enter MIDDLE",
                       "exit MIDDLE", "t MIDDLE->END", "enter END"]


def test_v1_guard_rejection_keeps_state_and_runs_no_actions(mod):
    b = _builder(mod)
    b.with_initial_state("START").with_state("END", True)
    b.with_exit_action("START", lambda c: c.log.append("exit"))
    b.with_transition().from_state("START").to_state("END").on_event("GO") \
        .with_guard(lambda c: len(c.log) > 0).create()
    fsm = b.build()
    ctx = Ctx()
    fsm.start(ctx)
    assert fsm.fire("GO", ctx) is False
    assert fsm.current_state == "START"
    assert ctx.log == []
    ctx.log.append("allow")
    assert fsm.fire("GO", ctx) is True
    assert fsm.current_state == "END"


def test_v1_transition_action_error_leaves_state_unchanged(mod):
    b = _builder(mod)
    b.with_initial_state("START").with_state("MIDDLE", False)

    def boom(c):
        raise ValueError("Boom")

    b.with_transition().from_state("START").to_state("MIDDLE").on_event("GO").with_action(boom).create()
    fsm = b.build()
    ctx = Ctx()
    fsm.start(ctx)
    with pytest.raises(ValueError):
        fsm.fire("GO", ctx)
    # The state is only updated after the transition actions, so it is still START here.
    assert fsm.current_state == "START"


def test_v1_per_state_notification_toggle_uses_the_source_state(mod):
    b = _builder(mod)
    b.with_initial_state("START").with_state("MIDDLE", False).with_state("END", True)
    b.with_transition().from_state("START").to_state("MIDDLE").on_event("GO1").create()
    b.with_transition().from_state("MIDDLE").to_state("END").on_event("GO2").create()
    b.set_state_notifications_enabled("START", False)
    seen = []
    b.with_global_listener(lambda f, t, e: seen.append((f, t, e)))
    fsm = b.build()
    ctx = Ctx()
    fsm.start(ctx)
    fsm.fire("GO1", ctx)
    fsm.fire("GO2", ctx)
    assert seen == [("MIDDLE", "END", "GO2")]


def test_v1_terminal_state_and_unknown_event_do_not_transition(mod):
    b = _builder(mod)
    b.with_initial_state("START").with_state("END", True)
    b.with_transition().from_state("START").to_state("END").on_event("GO").create()
    b.with_transition().from_state("END").to_state("START").on_event("BACK").create()
    fsm = b.build()
    ctx = Ctx()
    fsm.start(ctx)
    assert fsm.fire("NOPE", ctx) is False
    assert fsm.current_state == "START"
    assert fsm.fire("GO", ctx) is True
    # END is terminal, so even a declared transition out of it is ignored.
    assert fsm.fire("BACK", ctx) is False
    assert fsm.current_state == "END"


def test_v1_builder_validation_errors(mod):
    with pytest.raises(ValueError):
        _builder(mod).build()
    b = _builder(mod)
    b.with_initial_state("A")
    with pytest.raises(ValueError):
        b.with_entry_action("MISSING", lambda c: None)
    with pytest.raises(ValueError):
        b.with_transition().from_state("A").on_event("E").create()
    with pytest.raises(ValueError):
        b.with_transition().from_state("A").to_state("MISSING").on_event("E").create()
