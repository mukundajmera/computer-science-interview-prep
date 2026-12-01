import importlib.util
import os
import sys
import unittest


def _load(name, relpath):
    if name in sys.modules:
        return sys.modules[name]
    path = os.path.abspath(os.path.join(os.path.dirname(__file__), relpath))
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    sys.modules[name] = module
    spec.loader.exec_module(module)
    return module


v2 = _load("orchestrator_v2", "../v2-extended/orchestrator_v2.py")


def make_stack(plans, replans=None, tools=None):
    if tools is None:
        tools = [
            v2.FakeTool("calendar.check"),
            v2.FakeTool("calendar.create", required_parameters=("date",),
                        side_effect=True),
        ]
    planner = v2.FakePlanner(plans, replans)
    gateway = v2.ToolGateway(tools)
    approvals = v2.ApprovalManager()
    checkpoints = v2.CheckpointStore()
    orchestrator = v2.AgentOrchestrator(planner, gateway, approvals, checkpoints)
    return orchestrator, planner, gateway, approvals, checkpoints


class TestOrchestratorV2(unittest.TestCase):
    def test_plan_approve_execute_checkpoint_flow(self):
        plans = [
            v2.PlanStep("Check availability", "calendar.check",
                        {"date": "2024-01-15"}),
            v2.PlanStep("Book the meeting", "calendar.create",
                        {"date": "2024-01-15"}, requires_approval=True),
        ]
        orchestrator, planner, gateway, approvals, checkpoints = make_stack(plans)

        task_id = orchestrator.start("Book lunch with Priya on 2024-01-15")
        # The read-only step ran; the mutation paused for a human.
        self.assertEqual(v2.STATUS_AWAITING_APPROVAL,
                         orchestrator.statuses[task_id])
        preview = approvals.pending[task_id]
        self.assertEqual("Book the meeting", preview["action"])
        self.assertEqual("calendar.create", preview["tool"])
        self.assertEqual(1, gateway.tool_invocations)

        orchestrator.approve(task_id)
        self.assertEqual(v2.STATUS_COMPLETED, orchestrator.statuses[task_id])
        self.assertEqual(2, gateway.tool_invocations)
        history = checkpoints.history(task_id)
        self.assertEqual([0, 1], [r["step_index"] for r in history])
        self.assertEqual("task_1_step_1", history[1]["tool_call_id"])
        self.assertEqual("2024-01-15", history[1]["result"]["echo"]["date"])

    def test_schema_error_triggers_semantic_replan(self):
        bad = v2.PlanStep("Book with missing date", "calendar.create", {})
        fixed = v2.PlanStep("Book with extracted date", "calendar.create",
                            {"date": "2024-01-15"})
        orchestrator, planner, gateway, _, checkpoints = make_stack(
            [bad], replans=[[fixed]])

        task_id = orchestrator.start("Book lunch sometime")
        self.assertEqual(v2.STATUS_COMPLETED, orchestrator.statuses[task_id])
        self.assertEqual(2, planner.plan_calls)  # initial plan + one re-plan
        self.assertEqual(1, len(checkpoints.history(task_id)))

    def test_replan_budget_is_bounded(self):
        failing = v2.FakeTool("broken.api", always_fail=True)
        step = v2.PlanStep("Call broken api", "broken.api", {})
        orchestrator, planner, gateway, _, _ = make_stack(
            [step], replans=[[step], [step], [step]], tools=[failing])

        task_id = orchestrator.start("Use the broken api")
        self.assertEqual(v2.STATUS_FAILED, orchestrator.statuses[task_id])
        # Initial plan + MAX_REPLANS_PER_TASK re-plans, then it gives up.
        self.assertEqual(1 + v2.MAX_REPLANS_PER_TASK, planner.plan_calls)
        self.assertEqual(3, v2.MAX_REPLANS_PER_TASK)  # DESIGN.md failure table

    def test_rejected_task_cannot_be_approved_twice(self):
        plans = [v2.PlanStep("Send email", "email.send", {"to": "a@b.c"},
                             requires_approval=True)]
        tools = [v2.FakeTool("email.send", required_parameters=("to",),
                             side_effect=True)]
        orchestrator, _, _, approvals, _ = make_stack(plans, tools=tools)
        task_id = orchestrator.start("Email Alice")
        orchestrator.approve(task_id)
        self.assertEqual(v2.STATUS_COMPLETED, orchestrator.statuses[task_id])
        with self.assertRaises(KeyError):
            orchestrator.approve(task_id)

    def test_unknown_tool_fails_without_replan_when_no_replan_scripted(self):
        plans = [v2.PlanStep("Ghost tool", "ghost", {})]
        orchestrator, _, _, _, _ = make_stack(plans)
        task_id = orchestrator.start("Do something")
        self.assertEqual(v2.STATUS_FAILED, orchestrator.statuses[task_id])

    def test_transient_failure_retries_then_succeeds(self):
        flaky = v2.FakeTool("flaky.api", failures_before_success=2)
        plans = [v2.PlanStep("Call flaky api", "flaky.api", {})]
        orchestrator, _, gateway, _, _ = make_stack(plans, tools=[flaky])
        task_id = orchestrator.start("Use the flaky api")
        self.assertEqual(v2.STATUS_COMPLETED, orchestrator.statuses[task_id])
        self.assertEqual(3, gateway.tool_invocations)  # 2 failures + 1 success


if __name__ == '__main__':
    unittest.main()
