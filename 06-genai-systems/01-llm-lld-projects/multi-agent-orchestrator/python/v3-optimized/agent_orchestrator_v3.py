"""v3-optimized multi-agent orchestrator.

Optimizations over v2, each named by the project's own docs:
1. Scatter-gather parallel dispatch with a bounded worker pool
   (FOLLOW-UPS #3): v1/v2 route one message at a time, so five API-bound
   research calls run one after another. dispatch_fanout sends one
   message to several worker agents at once through a ThreadPoolExecutor
   bounded by max_workers and gathers every reply - the scatter-gather
   latency win the docs name for I/O-bound parallelizable sub-tasks.
2. Thread-safe blackboard (PITFALLS #2): once agents run in parallel,
   the plain dict blackboard is racy - the docs' concrete counterexample
   is a read-increment-write on a shared counter losing updates. v3
   wraps the blackboard in a lock with atomic get/set/increment, and the
   v3 coder uses the atomic increment for its turn counter.
3. Result caching for declared-pure agents (backlog-named
   optimization): an agent that sets ``cacheable = True`` declares
   process() a pure function of the message content - no blackboard
   reads or writes that a replay would skip. For those agents the
   supervisor caches the reply keyed by (role, normalized content) and
   replays it on a later identical dispatch, in dispatch_goal AND in
   dispatch_fanout, without re-invoking the agent. Hits do not consume
   turns or retries. The cache is bounded (max_cache_entries, LRU
   eviction). Agents that read or write the blackboard - the stock
   researcher/coder/reviewer - are NOT cached: their replies depend on
   state, and replaying them would silently skip their side effects
   (a cached run would end with an empty blackboard, and a reply
   decided from blackboard['code'] could be stale for a different
   history). Within a single dispatch_goal loop a repeated message is
   still reported as a cycle (the project's own semantics), so the
   cache only short-circuits work the cycle detector would not have
   flagged anyway.

Sequential behavior (routing, exact and semantic cycle detection,
per-agent retries, content budget) is carried over from v2 unchanged so
the v1/v2 scenarios keep passing against the v3 module.

Concurrency contract: dispatch_goal resets and rebinds self.state on
every run; dispatch_fanout binds the state object that is current when
it starts. Do not run dispatch_goal concurrently with dispatch_fanout
on the same orchestrator - the goal run would rebind self.state while
the fanout keeps writing to the detached one.
"""
import re
import threading
import typing
from collections import OrderedDict
from concurrent.futures import ThreadPoolExecutor
from dataclasses import dataclass, field


@dataclass
class AgentMessage:
    sender: str
    recipient: str
    role: str
    content: str
    step_index: int


@dataclass
class OrchestrationResult:
    success: bool
    final_result: str
    turns_used: int
    reason: str
    retries_used: int = 0
    cache_hits: int = 0


class TransientAgentError(Exception):
    """An agent failure worth retrying (rate limit, flaky tool call)."""


class ThreadSafeBlackboard:
    """PITFALLS #2: a lock-guarded dict with an atomic increment, so
    parallel agents cannot lose read-modify-write updates."""

    def __init__(self):
        self._data: typing.Dict[str, typing.Any] = {}
        self._lock = threading.Lock()

    def __getitem__(self, key: str) -> typing.Any:
        with self._lock:
            return self._data[key]

    def __setitem__(self, key: str, value: typing.Any) -> None:
        with self._lock:
            self._data[key] = value

    def __contains__(self, key: str) -> bool:
        with self._lock:
            return key in self._data

    def get(self, key: str, default: typing.Any = None) -> typing.Any:
        with self._lock:
            return self._data.get(key, default)

    def set(self, key: str, value: typing.Any) -> None:
        with self._lock:
            self._data[key] = value

    def increment(self, key: str) -> int:
        """Atomic read-increment-write; returns the new value."""
        with self._lock:
            self._data[key] = self._data.get(key, 0) + 1
            return self._data[key]

    def snapshot(self) -> typing.Dict[str, typing.Any]:
        with self._lock:
            return dict(self._data)


@dataclass
class AgentState:
    history: typing.List[AgentMessage] = field(default_factory=list)
    blackboard: ThreadSafeBlackboard = field(default_factory=ThreadSafeBlackboard)


class BaseAgent:
    # Opt-in: set True only when process() is a pure function of the
    # message content (no blackboard reads/writes a replay would skip).
    # The supervisor caches replies only from cacheable agents.
    cacheable = False

    def __init__(self, name: str, role: str):
        self.name = name
        self.role = role

    def process(self, message: AgentMessage, state: AgentState) -> AgentMessage:
        raise NotImplementedError


class ResearcherAgent(BaseAgent):
    def process(self, message: AgentMessage, state: AgentState) -> AgentMessage:
        research_data = f"Research data for: {message.content}"
        state.blackboard['research_data'] = research_data

        return AgentMessage(
            sender=self.name,
            recipient="coder",
            role=self.role,
            content=research_data,
            step_index=message.step_index + 1
        )


class CoderAgent(BaseAgent):
    def process(self, message: AgentMessage, state: AgentState) -> AgentMessage:
        research = state.blackboard.get('research_data', '')

        if "cycle_trigger" in message.content:
            code = "bad_code"
        elif "max_turns_trigger" in message.content:
            # Atomic under fanout: no lost updates (PITFALLS #2).
            turn_count = state.blackboard.increment('turn_count')
            code = f"max_turns_trigger_{turn_count}"
        elif "max_turns_trigger" in research:
            turn_count = state.blackboard.increment('turn_count')
            code = f"max_turns_trigger_{turn_count}"
        else:
            code = f"Code implementation using {research}"

        state.blackboard['code'] = code

        return AgentMessage(
            sender=self.name,
            recipient="reviewer",
            role=self.role,
            content=code,
            step_index=message.step_index + 1
        )


class ReviewerAgent(BaseAgent):
    def process(self, message: AgentMessage, state: AgentState) -> AgentMessage:
        code = state.blackboard.get('code', '')

        if code == "bad_code":
            return AgentMessage(
                sender=self.name,
                recipient="coder",
                role=self.role,
                content="cycle_trigger",
                step_index=message.step_index + 1
            )
        elif "max_turns_trigger" in code:
            return AgentMessage(
                sender=self.name,
                recipient="coder",
                role=self.role,
                content=f"max_turns_trigger_{code}",
                step_index=message.step_index + 1
            )
        elif "CONSENSUS" in message.content or "CONSENSUS" in code:
            return AgentMessage(
                sender=self.name,
                recipient="supervisor",
                role=self.role,
                content="CONSENSUS_REACHED",
                step_index=message.step_index + 1
            )
        else:
            state.blackboard['review'] = "Approved"
            return AgentMessage(
                sender=self.name,
                recipient="supervisor",
                role=self.role,
                content="Code approved",
                step_index=message.step_index + 1
            )


_TIMESTAMP_RE = re.compile(
    r"\d{4}-\d{2}-\d{2}([tT ]\d{2}:\d{2}(:\d{2})?(\.\d+)?(z|[+-]\d{2}:?\d{2})?)?"
    r"|\d{1,2}:\d{2}(:\d{2})?(\s*(am|pm|AM|PM))?"
)
_WS_RE = re.compile(r"\s+")


def normalize_content(content: str) -> str:
    """Same normalization as v2: strips timestamps, letter case and
    whitespace runs so decorated repeats compare equal."""
    no_ts = _TIMESTAMP_RE.sub("", content)
    return _WS_RE.sub(" ", no_ts).strip().lower()


class SupervisorOrchestratorV3:
    def __init__(self, max_retries: int = 2,
                 max_budget_chars: typing.Optional[int] = None,
                 max_workers: int = 4, cache_results: bool = True,
                 max_cache_entries: int = 1024):
        if max_workers < 1:
            raise ValueError("max_workers must be >= 1")
        if max_cache_entries < 1:
            raise ValueError("max_cache_entries must be >= 1")
        self.agents: typing.Dict[str, BaseAgent] = {}
        self.state = AgentState()
        self.max_retries = max_retries
        self.max_budget_chars = max_budget_chars
        self.max_workers = max_workers
        self.cache_results = cache_results
        self.max_cache_entries = max_cache_entries
        # (role, normalized content) -> (sender, recipient, content), LRU ordered
        self._reply_cache: "OrderedDict[typing.Tuple[str, str], typing.Tuple[str, str, str]]" = OrderedDict()
        self._cache_lock = threading.Lock()
        self.fanout_cache_hits = 0

    def register_agent(self, role: str, agent: BaseAgent):
        self.agents[role] = agent

    def cache_size(self) -> int:
        with self._cache_lock:
            return len(self._reply_cache)

    def _process_with_retries(self, agent: BaseAgent, message: AgentMessage,
                              state: AgentState) -> typing.Tuple[AgentMessage, int]:
        attempts = 0
        while True:
            try:
                return agent.process(message, state), attempts
            except TransientAgentError:
                attempts += 1
                if attempts > self.max_retries:
                    raise

    def _cached_reply(self, role: str, content: str,
                      agent: BaseAgent) -> typing.Optional[AgentMessage]:
        # Only declared-pure agents are cached: a replayed reply skips
        # the agent's side effects, which is wrong for stateful agents.
        if not self.cache_results or not getattr(agent, "cacheable", False):
            return None
        key = (role, normalize_content(content))
        with self._cache_lock:
            cached = self._reply_cache.get(key)
            if cached is not None:
                self._reply_cache.move_to_end(key)  # LRU: a hit refreshes recency
        if cached is None:
            return None
        sender, recipient, cached_content = cached
        return AgentMessage(sender=sender, recipient=recipient, role=role,
                            content=cached_content, step_index=-1)

    def _store_reply(self, role: str, request: AgentMessage, reply: AgentMessage,
                     agent: BaseAgent) -> None:
        if not self.cache_results or not getattr(agent, "cacheable", False):
            return
        key = (role, normalize_content(request.content))
        with self._cache_lock:
            self._reply_cache[key] = (reply.sender, reply.recipient, reply.content)
            self._reply_cache.move_to_end(key)
            while len(self._reply_cache) > self.max_cache_entries:
                self._reply_cache.popitem(last=False)  # evict least-recently-used

    def dispatch_fanout(self, content: str, roles: typing.List[str]) -> typing.List[AgentMessage]:
        """FOLLOW-UPS #3 scatter-gather: send one message to several
        agents concurrently through a pool bounded by max_workers, then
        gather every reply in role order. Agents share the thread-safe
        blackboard, so their writes merge safely. Each invocation goes
        through the same retry policy as dispatch_goal (a TransientAgentError
        is retried up to max_retries, then propagates) and the reply
        cache: cacheable agents are replayed without invocation and
        counted in fanout_cache_hits. The state object is bound once at
        entry (see the module header's concurrency contract)."""
        if not roles:
            return []
        for role in roles:
            if role not in self.agents:
                raise KeyError(f"Unknown recipient: {role}")

        state = self.state  # bind once: a concurrent dispatch_goal rebinds self.state
        self.fanout_cache_hits = 0

        def _invoke(role: str) -> AgentMessage:
            agent = self.agents[role]
            cached = self._cached_reply(role, content, agent)
            if cached is not None:
                with self._cache_lock:
                    self.fanout_cache_hits += 1
                return AgentMessage(
                    sender=cached.sender, recipient=cached.recipient,
                    role=role, content=cached.content, step_index=1)
            request = AgentMessage(
                sender="supervisor", recipient=role, role="supervisor",
                content=content, step_index=0)
            reply, _ = self._process_with_retries(agent, request, state)
            self._store_reply(role, request, reply, agent)
            return reply

        workers = min(self.max_workers, len(roles))
        with ThreadPoolExecutor(max_workers=workers) as pool:
            return list(pool.map(_invoke, roles))

    def dispatch_goal(self, goal: str, max_turns: int = 10) -> OrchestrationResult:
        # Fresh state per run; the rebinding is why the module header
        # forbids running dispatch_fanout concurrently with this method.
        self.state = AgentState()
        state = self.state

        if not self.agents:
            return OrchestrationResult(False, "", 0, "No agents registered")

        start_role = "researcher" if "researcher" in self.agents else list(self.agents.keys())[0]

        current_msg = AgentMessage(
            sender="supervisor",
            recipient=start_role,
            role="supervisor",
            content=goal,
            step_index=0
        )
        self.state.history.append(current_msg)

        seen_signatures = set()
        seen_semantic_signatures = set()
        retries_used = 0
        cache_hits = 0

        for turn in range(1, max_turns + 1):
            if current_msg.recipient == "supervisor":
                if current_msg.content == "CONSENSUS_REACHED":
                    return OrchestrationResult(True, current_msg.content, turn - 1, "Consensus", retries_used, cache_hits)
                return OrchestrationResult(True, current_msg.content, turn - 1, "Success", retries_used, cache_hits)

            if current_msg.recipient not in self.agents:
                return OrchestrationResult(False, current_msg.content, turn, f"Unknown recipient: {current_msg.recipient}", retries_used, cache_hits)

            role = current_msg.recipient
            agent = self.agents[role]

            cached = self._cached_reply(role, current_msg.content, agent)
            if cached is not None:
                cache_hits += 1
                next_msg = AgentMessage(
                    sender=cached.sender, recipient=cached.recipient,
                    role=role, content=cached.content,
                    step_index=current_msg.step_index + 1)
            else:
                try:
                    next_msg, attempts = self._process_with_retries(agent, current_msg, state)
                except TransientAgentError:
                    return OrchestrationResult(False, current_msg.content, turn,
                                               f"Agent failure after {self.max_retries} retries: {role}",
                                               retries_used + self.max_retries, cache_hits)
                retries_used += attempts
                self._store_reply(role, current_msg, next_msg, agent)
            self.state.history.append(next_msg)

            msg_signature = (next_msg.sender, next_msg.recipient, next_msg.content)
            if msg_signature in seen_signatures:
                return OrchestrationResult(False, next_msg.content, turn, "Cycle detected", retries_used, cache_hits)
            seen_signatures.add(msg_signature)

            semantic_signature = (next_msg.sender, next_msg.recipient, normalize_content(next_msg.content))
            if semantic_signature in seen_semantic_signatures:
                return OrchestrationResult(False, next_msg.content, turn, "Cycle detected (semantic)", retries_used, cache_hits)
            seen_semantic_signatures.add(semantic_signature)

            if next_msg.content == "CONSENSUS_REACHED":
                return OrchestrationResult(True, next_msg.content, turn, "Consensus", retries_used, cache_hits)

            if self.max_budget_chars is not None:
                total_chars = sum(len(m.content) for m in self.state.history)
                if total_chars > self.max_budget_chars:
                    return OrchestrationResult(False, next_msg.content, turn, "Budget exhausted", retries_used, cache_hits)

            current_msg = next_msg

        return OrchestrationResult(False, current_msg.content, max_turns, "Turn exhaustion", retries_used, cache_hits)
