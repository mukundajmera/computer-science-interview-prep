import hashlib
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



ip = _load("inference_platform_v2_priority", "../v2-extended/inference_platform.py")


def req(rid, priority=0, tenant="acme"):
    return ip.InferenceRequest(id=rid, tenant_id=tenant, prompt="prompt for " + rid,
                               max_tokens=8, priority=priority)


def make(batch=1, quota=100):
    scheduler = ip.ContinuousBatchingScheduler(max_batch_size=batch)
    router = ip.Router()
    platform = ip.ServingPlatform(scheduler=scheduler, router=router,
                                  quota_capacity=quota, quota_refill=quota)
    router.add_route(ip.Worker("gpu-0", ip.FakeModelEngine()), 1)
    return platform, scheduler


def order(platform):
    return [seq.request.id for _, seq in platform.run()]


class CrashOnceEngine(ip.ModelEngine):
    def __init__(self):
        self.calls = 0
        self._inner = ip.FakeModelEngine()

    def prefill(self, request):
        self.calls += 1
        if self.calls == 1:
            raise ip.WorkerError("simulated crash")
        return self._inner.prefill(request)

    def decode_step(self, handle):
        return self._inner.decode_step(handle)


class TestPriorityV2(unittest.TestCase):
    def test_lower_priority_numbers_run_first(self):
        platform, _ = make()
        for rid, priority in (("a", 2), ("b", 0), ("c", 1), ("d", 0)):
            platform.submit(req(rid, priority))
        self.assertEqual(order(platform), ["b", "d", "c", "a"])

    def test_equal_priorities_keep_arrival_order(self):
        platform, _ = make()
        for rid in ("x", "y", "z"):
            platform.submit(req(rid))
        self.assertEqual(order(platform), ["x", "y", "z"])

    def test_default_priority_is_zero_and_urgent_beats_default(self):
        self.assertEqual(ip.InferenceRequest("i", "t", "p").priority, 0)
        platform, _ = make()
        platform.submit(req("late", 5))
        platform.submit(ip.InferenceRequest("plain", "acme", "plain prompt", max_tokens=8))
        self.assertEqual(order(platform), ["plain", "late"])

    def test_a_late_urgent_request_jumps_the_waiting_queue(self):
        platform, scheduler = make()
        platform.submit(req("first", 3))
        scheduler.step()  # "first" is running; the batch holds one
        platform.submit(req("slow", 3))
        platform.submit(req("urgent", 0))
        self.assertEqual(order(platform), ["first", "urgent", "slow"])

    def test_a_larger_batch_injects_by_priority_too(self):
        platform, scheduler = make(batch=2)
        for rid, priority in (("a", 4), ("b", 3), ("c", 1)):
            platform.submit(req(rid, priority))
        scheduler.step()
        running = [seq.request.id for seqs in scheduler._running.values() for seq in seqs]
        self.assertEqual(sorted(running), ["b", "c"])
        self.assertEqual([r.id for _, r, _ in scheduler._waiting], ["a"])

    def test_negative_priority_is_rejected_before_the_quota_is_used(self):
        platform, _ = make(quota=1)
        with self.assertRaises(ValueError) as ctx:
            platform.submit(req("bad", -1))
        self.assertEqual(str(ctx.exception), "priority cannot be negative")
        platform.submit(req("ok", 0))  # the quota token was not spent

    def test_priority_does_not_bypass_the_tenant_quota(self):
        platform, _ = make(quota=1)
        platform.submit(req("one", 5))
        with self.assertRaises(ip.QuotaExceeded):
            platform.submit(req("urgent", 0))

    def test_a_retried_request_keeps_its_priority(self):
        scheduler = ip.ContinuousBatchingScheduler(max_batch_size=1)
        router = ip.Router()
        platform = ip.ServingPlatform(scheduler=scheduler, router=router, max_retries=1)
        router.add_route(ip.Worker("flaky", CrashOnceEngine()), 1)
        router.add_route(ip.Worker("ok", ip.FakeModelEngine()), 1)
        # Slot 0 of 2 (the first route, the flaky worker) for this id.
        rid = next("r%d" % n for n in range(50)
                   if int(hashlib.sha256(("r%d" % n).encode("utf-8")).hexdigest(), 16) % 2 == 0)
        worker, _ = platform.submit(req(rid, 2))
        self.assertEqual(worker.name, "flaky")
        completed = platform.run()
        by_id = {seq.request.id: seq for _, seq in completed}
        self.assertEqual((by_id[rid].retries, by_id[rid].request.priority), (1, 2))
        self.assertEqual(len(completed), 1)

    def test_equal_priorities_keep_arrival_order_even_when_ids_sort_differently(self):
        platform, _ = make()
        for rid in ("z", "y", "x"):
            platform.submit(req(rid, 1))
        self.assertEqual(order(platform), ["z", "y", "x"])


if __name__ == "__main__":
    unittest.main()
