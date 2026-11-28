import os
import sys
import threading
import time

import pytest

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v3-optimized')))

from agent_orchestrator_v3 import (
    SupervisorOrchestratorV3,
    ResearcherAgent,
    CoderAgent,
    ReviewerAgent,
    BaseAgent,
    AgentMessage,
    TransientAgentError,
    ThreadSafeBlackboard,
    normalize_content,
)


def _standard_orchestrator(**kwargs):
    orchestrator = SupervisorOrchestratorV3(**kwargs)
    orchestrator.register_agent("researcher", ResearcherAgent("res1", "researcher"))
    orchestrator.register_agent("coder", CoderAgent("cod1", "coder"))
    orchestrator.register_agent("reviewer", ReviewerAgent("rev1", "reviewer"))
    return orchestrator


# ---- Parity: the v1/v2 scenarios re-run against the v3 module ----

def test_supervisor_worker_handoff():
    orchestrator = _standard_orchestrator()
    result = orchestrator.dispatch_goal("Build a web server")

    assert result.success is True
    assert result.reason == "Success"
    assert "Code approved" in result.final_result
    assert len(orchestrator.state.history) == 4


def test_max_turns_termination():
    orchestrator = _standard_orchestrator()
    result = orchestrator.dispatch_goal("max_turns_trigger", max_turns=5)

    assert result.success is False
    assert result.reason == "Turn exhaustion"
    assert result.turns_used == 5


def test_cycle_detection():
    orchestrator = _standard_orchestrator()
    result = orchestrator.dispatch_goal("cycle_trigger")

    assert result.success is False
    assert result.reason == "Cycle detected"


def test_blackboard_state_consistency():
    orchestrator = _standard_orchestrator()
    result = orchestrator.dispatch_goal("Build a model")

    assert result.success is True
    assert "research_data" in orchestrator.state.blackboard
    assert "code" in orchestrator.state.blackboard
    assert orchestrator.state.blackboard['review'] == "Approved"


class TimestampedCoder(CoderAgent):
    """Produces bad code with a fresh timestamp on every retry, so its
    replies never repeat exactly."""

    def __init__(self, name, role):
        super().__init__(name, role)
        self.attempts = 0

    def process(self, message, state):
        if "cycle_trigger" in message.content:
            self.attempts += 1
            code = f"bad_code generated at 2026-11-28T22:00:{self.attempts:02d}"
            state.blackboard['code'] = code
            return AgentMessage(
                sender=self.name,
                recipient="reviewer",
                role=self.role,
                content=code,
                step_index=message.step_index + 1
            )
        return super().process(message, state)


class RephrasingReviewer(ReviewerAgent):
    """Rejects bad code with a fresh timestamp each time, the exact
    decoration that blinds v1's exact-string cycle check."""

    def __init__(self, name, role):
        super().__init__(name, role)
        self.rejections = 0

    def process(self, message, state):
        if "bad_code" in state.blackboard.get('code', ''):
            self.rejections += 1
            return AgentMessage(
                sender=self.name,
                recipient="coder",
                role=self.role,
                content=f"cycle_trigger rejected at 2026-11-28T22:05:{self.rejections:02d}",
                step_index=message.step_index + 1
            )
        return super().process(message, state)


def test_semantic_cycle_detected_despite_rephrasing():
    orchestrator = _standard_orchestrator()
    orchestrator.register_agent("coder", TimestampedCoder("cod1", "coder"))
    orchestrator.register_agent("reviewer", RephrasingReviewer("rev1", "reviewer"))

    result = orchestrator.dispatch_goal("cycle_trigger", max_turns=10)

    assert result.success is False
    assert result.reason == "Cycle detected (semantic)"
    assert result.turns_used < 10  # halted early, not by turn exhaustion


def test_normalize_strips_timestamps_and_case():
    a = normalize_content("Rejected at 2026-11-28T22:00:01  PLEASE fix")
    b = normalize_content("rejected   at 2026-11-28T23:59:59 please fix")
    assert a == b


def test_normalize_keeps_counters_distinct():
    assert normalize_content("max_turns_trigger_1") != normalize_content("max_turns_trigger_2")


class FlakyResearcher(ResearcherAgent):
    def __init__(self, name, role, failures_before_success):
        super().__init__(name, role)
        self.failures_left = failures_before_success
        self.attempts = 0

    def process(self, message, state):
        self.attempts += 1
        if self.failures_left > 0:
            self.failures_left -= 1
            raise TransientAgentError("rate limited")
        return super().process(message, state)


def test_transient_failure_retried_and_run_succeeds():
    orchestrator = _standard_orchestrator(max_retries=2)
    flaky = FlakyResearcher("res1", "researcher", failures_before_success=2)
    orchestrator.register_agent("researcher", flaky)

    result = orchestrator.dispatch_goal("Build a web server")

    assert result.success is True
    assert result.retries_used == 2
    assert flaky.attempts == 3


def test_retry_exhaustion_fails_cleanly():
    orchestrator = _standard_orchestrator(max_retries=2)
    orchestrator.register_agent("researcher", FlakyResearcher("res1", "researcher", failures_before_success=99))

    result = orchestrator.dispatch_goal("Build a web server")

    assert result.success is False
    assert "retries" in result.reason
    assert result.retries_used == 2


def test_budget_exhaustion_halts_run():
    orchestrator = _standard_orchestrator(max_budget_chars=20)
    result = orchestrator.dispatch_goal("Build a web server with a very long goal string")

    assert result.success is False
    assert result.reason == "Budget exhausted"


def test_run_within_budget_succeeds():
    orchestrator = _standard_orchestrator(max_budget_chars=100000)
    result = orchestrator.dispatch_goal("Build a web server")

    assert result.success is True
    assert result.reason == "Success"


# ---- v3 optimization 1: scatter-gather fanout with a bounded pool ----

class EchoAgent(BaseAgent):
    """I/O-bound worker stand-in: sleeps, records the call, echoes.
    Declared pure (cacheable) by default so fanout cache tests can
    exercise the replay path."""

    def __init__(self, name, role, delay=0.0, cacheable=True):
        super().__init__(name, role)
        self.delay = delay
        self.calls = 0
        self.cacheable = cacheable

    def process(self, message, state):
        self.calls += 1
        if self.delay:
            time.sleep(self.delay)
        state.blackboard.set(f"seen_{self.role}_{self.calls}", message.content)
        return AgentMessage(
            sender=self.name,
            recipient="supervisor",
            role=self.role,
            content=f"{self.role} handled: {message.content}",
            step_index=message.step_index + 1
        )


def _echo_orchestrator(roles, delays=None, **kwargs):
    orchestrator = SupervisorOrchestratorV3(**kwargs)
    for i, role in enumerate(roles):
        delay = delays[i] if delays else 0.0
        orchestrator.register_agent(role, EchoAgent(f"agent-{role}", role, delay))
    return orchestrator


def test_fanout_gathers_every_reply_in_role_order():
    roles = ["w1", "w2", "w3"]
    orchestrator = _echo_orchestrator(roles)

    replies = orchestrator.dispatch_fanout("collect stats", roles)

    assert [r.role for r in replies] == roles
    assert all("collect stats" in r.content for r in replies)
    # Every worker's blackboard write merged into the shared state.
    assert orchestrator.state.blackboard.get("seen_w1_1") == "collect stats"
    assert orchestrator.state.blackboard.get("seen_w3_1") == "collect stats"


def test_fanout_runs_workers_concurrently():
    roles = ["w1", "w2", "w3"]
    orchestrator = _echo_orchestrator(roles, delays=[0.2, 0.2, 0.2], max_workers=3)

    start = time.monotonic()
    orchestrator.dispatch_fanout("parallel research", roles)
    elapsed = time.monotonic() - start

    # Sequential execution would take ~0.6s; a real pool finishes in
    # roughly the slowest worker's time. Generous bound for slow CI.
    assert elapsed < 0.5


def test_fanout_respects_the_bounded_pool():
    active = 0
    max_active = 0
    active_lock = threading.Lock()

    class ConcurrencyProbe(BaseAgent):
        def process(self, message, state):
            nonlocal active, max_active
            with active_lock:
                active += 1
                max_active = max(max_active, active)
            time.sleep(0.05)
            with active_lock:
                active -= 1
            return AgentMessage(self.name, "supervisor", self.role,
                                "done", message.step_index + 1)

    roles = ["p1", "p2", "p3", "p4", "p5"]
    orchestrator = SupervisorOrchestratorV3(max_workers=2)
    for role in roles:
        orchestrator.register_agent(role, ConcurrencyProbe(role, role))

    replies = orchestrator.dispatch_fanout("probe", roles)

    assert len(replies) == 5
    assert max_active <= 2  # the pool bound held


def test_fanout_rejects_unknown_role():
    orchestrator = _echo_orchestrator(["w1"])
    with pytest.raises(KeyError):
        orchestrator.dispatch_fanout("x", ["w1", "ghost"])


def test_max_workers_must_be_positive():
    with pytest.raises(ValueError):
        SupervisorOrchestratorV3(max_workers=0)


# ---- v3 optimization 2: thread-safe blackboard (PITFALLS #2) ----

def test_parallel_increments_lose_no_updates():
    class CountingAgent(BaseAgent):
        def process(self, message, state):
            n = state.blackboard.increment('hits')
            return AgentMessage(self.name, "supervisor", self.role,
                                f"hit {n}", message.step_index + 1)

    orchestrator = SupervisorOrchestratorV3(max_workers=8)
    orchestrator.register_agent("counter", CountingAgent("c1", "counter"))

    replies = orchestrator.dispatch_fanout("bump", ["counter"] * 50)

    assert len(replies) == 50
    # Without an atomic increment, 50 racing read-modify-writes would
    # land below 50 (the docs' concrete counterexample).
    assert orchestrator.state.blackboard['hits'] == 50


def test_blackboard_snapshot_is_a_copy():
    blackboard = ThreadSafeBlackboard()
    blackboard.set('k', 'v1')
    snap = blackboard.snapshot()
    blackboard.set('k', 'v2')
    assert snap == {'k': 'v1'}


# ---- v3 optimization 3: result caching (declared-pure agents only) ----

class CountingResearcher(ResearcherAgent):
    def __init__(self, name, role, cacheable=True):
        super().__init__(name, role)
        self.calls = 0
        self.cacheable = cacheable

    def process(self, message, state):
        self.calls += 1
        return super().process(message, state)


def test_repeated_goal_replays_cached_replies():
    orchestrator = _standard_orchestrator()
    counter = CountingResearcher("res1", "researcher")
    orchestrator.register_agent("researcher", counter)

    first = orchestrator.dispatch_goal("Build a web server")
    second = orchestrator.dispatch_goal("Build a web server")

    assert first.success is True and second.success is True
    assert first.final_result == second.final_result
    assert first.cache_hits == 0
    # Only the (cacheable) researcher replays; the stateful coder and
    # reviewer are never cached, so they re-run against the live state.
    assert second.cache_hits == 1
    assert counter.calls == 1  # the cacheable agent was not re-invoked
    # Documented semantics: a replay skips the agent's side effects, so
    # the replayed run's blackboard has no research_data write. That is
    # exactly why caching is restricted to declared-pure agents.
    assert "research_data" not in orchestrator.state.blackboard


def test_cache_key_ignores_timestamp_decoration():
    orchestrator = _standard_orchestrator()
    counter = CountingResearcher("res1", "researcher")
    orchestrator.register_agent("researcher", counter)

    orchestrator.dispatch_goal("Build a cache at 2026-11-28T10:00:00")
    decorated = orchestrator.dispatch_goal("build a cache at 2026-11-29T11:00:00")

    # Normalized goals collide, so the researcher reply replays from cache.
    assert decorated.success is True
    assert decorated.cache_hits == 1
    assert counter.calls == 1


def test_stateful_agents_are_never_cached():
    orchestrator = _standard_orchestrator()
    counter = CountingResearcher("res1", "researcher", cacheable=False)
    orchestrator.register_agent("researcher", counter)

    orchestrator.dispatch_goal("Build a web server")
    second = orchestrator.dispatch_goal("Build a web server")

    # No cacheable agent in the chain: nothing was stored or replayed.
    assert second.cache_hits == 0
    assert counter.calls == 2
    # And the stateful run's side effects all landed on the blackboard.
    assert "research_data" in orchestrator.state.blackboard


def test_cache_disabled_reinvokes_agents():
    orchestrator = _standard_orchestrator(cache_results=False)
    counter = CountingResearcher("res1", "researcher")
    orchestrator.register_agent("researcher", counter)

    orchestrator.dispatch_goal("Build a web server")
    second = orchestrator.dispatch_goal("Build a web server")

    assert second.success is True
    assert second.cache_hits == 0
    assert counter.calls == 2


def test_fanout_reads_the_cache():
    roles = ["w1", "w2", "w3"]
    orchestrator = _echo_orchestrator(roles)

    orchestrator.dispatch_fanout("collect stats", roles)
    assert orchestrator.fanout_cache_hits == 0  # first run: all misses
    replies = orchestrator.dispatch_fanout("collect stats", roles)

    # Second identical fanout: every reply replayed, no agent invoked.
    assert orchestrator.fanout_cache_hits == 3
    assert [r.content for r in replies] == [
        "w1 handled: collect stats", "w2 handled: collect stats",
        "w3 handled: collect stats"]
    for role in roles:
        assert getattr(orchestrator.agents[role], "calls") == 1


def test_cache_bounded_with_lru_eviction():
    orchestrator = _echo_orchestrator(["w"], max_cache_entries=2)
    agent = orchestrator.agents["w"]

    orchestrator.dispatch_fanout("a", ["w"])
    orchestrator.dispatch_fanout("b", ["w"])
    orchestrator.dispatch_fanout("c", ["w"])  # evicts "a" (least recently used)

    assert orchestrator.cache_size() == 2
    orchestrator.dispatch_fanout("b", ["w"])  # hit: b was still cached
    assert agent.calls == 3
    orchestrator.dispatch_fanout("a", ["w"])  # miss: a was evicted
    assert agent.calls == 4


def test_max_cache_entries_must_be_positive():
    with pytest.raises(ValueError):
        SupervisorOrchestratorV3(max_cache_entries=0)


def test_fanout_retries_transient_failures():
    class FlakyEcho(EchoAgent):
        def __init__(self, name, role):
            super().__init__(name, role)
            self.failures_left = 1

        def process(self, message, state):
            if self.failures_left > 0:
                self.failures_left -= 1
                raise TransientAgentError("rate limited")
            return super().process(message, state)

    orchestrator = SupervisorOrchestratorV3(max_retries=2)
    flaky = FlakyEcho("f1", "worker")
    orchestrator.register_agent("worker", flaky)

    replies = orchestrator.dispatch_fanout("go", ["worker"])

    assert len(replies) == 1
    assert "worker handled: go" == replies[0].content


def test_fanout_retry_exhaustion_propagates():
    class AlwaysFailing(EchoAgent):
        def process(self, message, state):
            raise TransientAgentError("down")

    orchestrator = SupervisorOrchestratorV3(max_retries=1)
    orchestrator.register_agent("worker", AlwaysFailing("f1", "worker"))

    with pytest.raises(TransientAgentError):
        orchestrator.dispatch_fanout("go", ["worker"])
