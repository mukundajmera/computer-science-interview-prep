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
v3 = _load("orchestrator_v3", "../v3-optimized/orchestrator_v3.py")


class TestOrchestratorV3(unittest.TestCase):
    def test_v3_reuses_the_shared_v2_module(self):
        self.assertIs(v2, v3.v2)
        self.assertIs(v2.ToolGateway, v3.ResilientToolGateway.__bases__[0])

    def test_duplicate_tool_call_served_from_idempotency_cache(self):
        # Measurable difference, exact operation counts: a replayed
        # tool_call_id (e.g. a retry after a lost response) must not
        # re-execute the tool.
        for gateway_cls, expected_runs, expected_hits in (
                (v2.ToolGateway, 2, None),
                (v3.ResilientToolGateway, 1, 1)):
            tool = v2.FakeTool("email.send")
            gateway = gateway_cls([tool])
            first = gateway.execute("call_1", "email.send", {"to": "a@b.c"})
            second = gateway.execute("call_1", "email.send", {"to": "a@b.c"})
            self.assertEqual(first, second)
            self.assertEqual(expected_runs, gateway.tool_invocations)
            self.assertEqual(expected_runs, tool.calls)
            if expected_hits is not None:
                self.assertEqual(expected_hits, gateway.cache.hits)

    def test_circuit_breaker_opens_after_five_failures(self):
        # DESIGN.md: "Circuit breaker: per-tool (open after 5 failures)".
        self.assertEqual(5, v3.CIRCUIT_BREAKER_THRESHOLD)
        retries = v2.DEFAULT_TOOL_RETRIES  # 3 -> 4 underlying runs per call
        for gateway_cls, expect_circuit in (
                (v2.ToolGateway, False),
                (v3.ResilientToolGateway, True)):
            tool = v2.FakeTool("down.api", always_fail=True)
            gateway = gateway_cls([tool])
            circuit_errors = 0
            tool_errors = 0
            for index in range(8):
                try:
                    gateway.execute("call_%d" % index, "down.api", {})
                except v2.ToolError:
                    tool_errors += 1
                except v3.CircuitOpenError:
                    circuit_errors += 1
            if expect_circuit:
                self.assertEqual(5, tool_errors)
                self.assertEqual(3, circuit_errors)
                self.assertEqual(5 * (1 + retries), tool.calls)
                self.assertEqual(3, gateway.circuit_short_circuits)
            else:
                self.assertEqual(8, tool_errors)
                self.assertEqual(0, circuit_errors)
                self.assertEqual(8 * (1 + retries), tool.calls)

    def test_orchestrator_runs_end_to_end_on_v3_gateway(self):
        plans = [
            v2.PlanStep("Check availability", "calendar.check",
                        {"date": "2024-01-15"}),
            v2.PlanStep("Book the meeting", "calendar.create",
                        {"date": "2024-01-15"}, requires_approval=True),
        ]
        tools = [
            v2.FakeTool("calendar.check"),
            v2.FakeTool("calendar.create", required_parameters=("date",),
                        side_effect=True),
        ]
        gateway = v3.ResilientToolGateway(tools)
        orchestrator = v2.AgentOrchestrator(
            v2.FakePlanner(plans), gateway, v2.ApprovalManager(),
            v2.CheckpointStore())
        task_id = orchestrator.start("Book lunch")
        orchestrator.approve(task_id)
        self.assertEqual(v2.STATUS_COMPLETED, orchestrator.statuses[task_id])
        self.assertEqual(2, gateway.tool_invocations)
        self.assertEqual(0, gateway.cache.hits)  # distinct tool_call_ids

    def test_idempotency_cache_is_bounded(self):
        cache = v3.IdempotencyCache(capacity=2)
        cache.put("a", 1)
        cache.put("b", 2)
        cache.put("c", 3)
        self.assertEqual((False, None), cache.get("a"))  # evicted oldest
        self.assertEqual((True, 2), cache.get("b"))
        self.assertEqual((True, 3), cache.get("c"))
        self.assertEqual(2, cache.hits)


if __name__ == '__main__':
    unittest.main()
