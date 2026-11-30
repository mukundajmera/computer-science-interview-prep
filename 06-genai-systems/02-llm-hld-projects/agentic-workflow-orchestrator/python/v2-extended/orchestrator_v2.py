"""v2-extended: agentic orchestration on top of v1's static node graph.

Implements the DESIGN.md agent engine: an LLM Planner that decomposes a
natural-language instruction into tool-calling steps, a Tool Gateway that
validates parameters against each tool's schema, a human-in-the-loop
approval gate for side-effecting steps, per-step checkpointing (the durable
execution model), and re-planning on permanent failure.

Everything heavyweight sits behind an ABC with a deterministic fake:
Planner, Tool. No network, no SDK, no wall-clock behaviour.
"""

import itertools
from abc import ABC, abstractmethod
from typing import Any, Dict, List, Optional

# Constants from DESIGN.md (verbatim values).
DEFAULT_TOOL_TIMEOUT_S = 30
DEFAULT_TOOL_RETRIES = 3
MAX_REPLANS_PER_TASK = 3
APPROVAL_TIMEOUT_HOURS = 24

# Statuses from DESIGN.md: planning, awaiting_approval, completed, failed.
STATUS_PLANNING = "planning"
STATUS_AWAITING_APPROVAL = "awaiting_approval"
STATUS_COMPLETED = "completed"
STATUS_FAILED = "failed"


class ToolError(Exception):
    """Permanent tool failure (retries exhausted)."""


class SchemaValidationError(Exception):
    """Tool call parameters failed the tool's schema."""


class PlanStep(object):
    def __init__(self, action, tool, parameters, requires_approval=False):
        self.action = action
        self.tool = tool
        self.parameters = dict(parameters)
        self.requires_approval = requires_approval


class Planner(ABC):
    """LLM planner (DESIGN.md section 5)."""

    @abstractmethod
    def plan(self, instruction, error=None):
        # type: (str, Optional[Exception]) -> List[PlanStep]
        """Decompose an instruction into steps; with `error`, re-plan."""


class FakePlanner(Planner):
    """Deterministic planner: canned plans, scripted re-plans."""

    def __init__(self, plans, replans=None):
        # plans: List[PlanStep]; replans: List[List[PlanStep]] consumed in order.
        self._plans = plans
        self._replans = list(replans or [])
        self.plan_calls = 0

    def plan(self, instruction, error=None):
        self.plan_calls += 1
        if error is not None:
            if not self._replans:
                raise ToolError("planner has no re-plan for %r" % instruction)
            return list(self._replans.pop(0))
        return list(self._plans)


class Tool(ABC):
    """External API behind the Tool Gateway (DESIGN.md section 2)."""

    name = ""
    required_parameters = ()  # JSON-schema-lite: required keys
    side_effect = False       # DESIGN: mutations require approval

    @abstractmethod
    def run(self, parameters):
        # type: (Dict[str, Any]) -> Any
        """Execute the call."""


class FakeTool(Tool):
    """Deterministic tool; optionally scripted to fail permanently."""

    def __init__(self, name, required_parameters=(), side_effect=False,
                     failures_before_success=0, always_fail=False):
        self.name = name
        self.required_parameters = tuple(required_parameters)
        self.side_effect = side_effect
        self._failures_left = failures_before_success
        self._always_fail = always_fail
        self.calls = 0

    def run(self, parameters):
        self.calls += 1
        if self._always_fail:
            raise RuntimeError("%s unavailable" % self.name)
        if self._failures_left > 0:
            self._failures_left -= 1
            raise RuntimeError("%s transient failure" % self.name)
        return {"tool": self.name, "echo": dict(parameters)}


class CheckpointStore(object):
    """In-memory stand-in for the DESIGN.md PostgreSQL checkpoints."""

    def __init__(self):
        self._records = []

    def save(self, task_id, step_index, status, tool_call_id, result):
        self._records.append({
            "task_id": task_id,
            "step_index": step_index,
            "status": status,
            "tool_call_id": tool_call_id,
            "result": result,
        })

    def history(self, task_id):
        return [r for r in self._records if r["task_id"] == task_id]


class ApprovalManager(object):
    """Human-in-the-loop gate (DESIGN.md section 4)."""

    def __init__(self):
        self.pending = {}   # task_id -> preview dict
        self.decisions = {}  # task_id -> bool

    def request(self, task_id, step):
        self.pending[task_id] = {
            "action": step.action,
            "tool": step.tool,
            "parameters": dict(step.parameters),
        }

    def approve(self, task_id):
        if task_id not in self.pending:
            raise KeyError("no pending approval for %s" % task_id)
        del self.pending[task_id]
        self.decisions[task_id] = True

    def reject(self, task_id):
        if task_id not in self.pending:
            raise KeyError("no pending approval for %s" % task_id)
        del self.pending[task_id]
        self.decisions[task_id] = False


class ToolGateway(object):
    """Unified safe interface to tools (DESIGN.md section 2).

    v2: parameter validation + per-tool retry policy. Idempotency caching
    and circuit breaking arrive in v3.
    """

    def __init__(self, tools, max_retries=DEFAULT_TOOL_RETRIES):
        self._tools = {t.name: t for t in tools}
        self.max_retries = max_retries
        self.tool_invocations = 0  # real underlying tool runs, for tests

    def execute(self, tool_call_id, tool_name, parameters):
        tool = self._tools.get(tool_name)
        if tool is None:
            raise ToolError("unknown tool %r" % tool_name)
        missing = [k for k in tool.required_parameters if k not in parameters]
        if missing:
            raise SchemaValidationError(
                "%s missing parameters %s" % (tool_name, missing))
        attempts = 0
        while True:
            self.tool_invocations += 1
            try:
                return tool.run(parameters)
            except Exception:
                attempts += 1
                if attempts > self.max_retries:
                    raise ToolError(
                        "%s failed after %d attempts" % (tool_name, attempts))


class AgentOrchestrator(object):
    """Plan -> approve -> execute -> checkpoint loop (DESIGN.md section 1)."""

    def __init__(self, planner, gateway, approvals, checkpoints):
        self.planner = planner
        self.gateway = gateway
        self.approvals = approvals
        self.checkpoints = checkpoints
        self.statuses = {}
        self._task_ids = itertools.count(1)
        self._resumable = {}  # task_id -> (steps, next_index)

    def start(self, instruction):
        task_id = "task_%d" % next(self._task_ids)
        self.statuses[task_id] = STATUS_PLANNING
        steps = self.planner.plan(instruction)
        self._run(task_id, steps, 0, replans_left=MAX_REPLANS_PER_TASK,
                  instruction=instruction)
        return task_id

    def approve(self, task_id):
        if self.statuses.get(task_id) != STATUS_AWAITING_APPROVAL:
            raise KeyError("task %s is not awaiting approval" % task_id)
        self.approvals.approve(task_id)
        steps, approved_index = self._resumable[task_id]
        self._run(task_id, steps, approved_index,
                  replans_left=MAX_REPLANS_PER_TASK, instruction=None,
                  approved_index=approved_index)

    def _run(self, task_id, steps, start_index, replans_left, instruction,
             approved_index=None):
        for index in range(start_index, len(steps)):
            step = steps[index]
            if step.requires_approval and index != approved_index:
                self.approvals.request(task_id, step)
                self.statuses[task_id] = STATUS_AWAITING_APPROVAL
                self._resumable[task_id] = (steps, index)
                return  # release the worker (DESIGN.md section 4)
            tool_call_id = "%s_step_%d" % (task_id, index)
            try:
                result = self.gateway.execute(
                    tool_call_id, step.tool, step.parameters)
            except (ToolError, SchemaValidationError) as exc:
                if replans_left > 0 and instruction is not None:
                    # DESIGN.md: permanent failure -> LLM re-plans (max 3).
                    try:
                        steps = self.planner.plan(instruction, error=exc)
                    except ToolError:
                        steps = None
                    if steps is not None:
                        self._run(task_id, steps, 0, replans_left - 1,
                                  instruction)
                        return  # re-planned steps re-gate their approvals
                self.statuses[task_id] = STATUS_FAILED
                self.checkpoints.save(task_id, index, STATUS_FAILED,
                                      tool_call_id, None)
                return
            self.checkpoints.save(task_id, index, "completed",
                                  tool_call_id, result)
        self._resumable.pop(task_id, None)
        self.statuses[task_id] = STATUS_COMPLETED
