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

    def _direct(self, entries, batch=1):
        """Queues (worker_name, request, retries) straight on the scheduler, in order."""
        scheduler = ip.ContinuousBatchingScheduler(max_batch_size=batch)
        router = ip.Router()
        platform = ip.ServingPlatform(scheduler=scheduler, router=router)
        workers = {}
        for name, _, _ in entries:
            if name not in workers:
                workers[name] = ip.Worker(name, ip.FakeModelEngine())
                router.add_route(workers[name], 1)
        for name, request, retries in entries:
            scheduler.submit(workers[name], request, retries=retries)
        return platform

    def test_equal_priority_ignores_prompt_length_worker_name_and_id_length(self):
        # Arrival order is deliberately the reverse of every candidate tie-break key:
        # prompt length ascending, worker name descending, id length descending.
        entries = []
        for rid, name, words in (("long-id-1", "w-c", 1), ("mid-id", "w-b", 5), ("s", "w-a", 9)):
            request = ip.InferenceRequest(id=rid, tenant_id="acme",
                                          prompt=" ".join(["w"] * words), max_tokens=8, priority=1)
            entries.append((name, request, 0))
        self.assertEqual(order(self._direct(entries)), ["long-id-1", "mid-id", "s"])
        # Same again with every tie-break key pointing the other way.
        entries = []
        for rid, name, words in (("s", "w-a", 9), ("mid-id", "w-b", 5), ("long-id-1", "w-c", 1)):
            request = ip.InferenceRequest(id=rid, tenant_id="acme",
                                          prompt=" ".join(["w"] * words), max_tokens=8, priority=1)
            entries.append((name, request, 0))
        self.assertEqual(order(self._direct(entries)), ["s", "mid-id", "long-id-1"])

    def test_a_retried_urgent_request_still_beats_a_waiting_lower_priority_one(self):
        retried = ip.InferenceRequest(id="retried", tenant_id="acme", prompt="a b", max_tokens=8, priority=0)
        fresh = ip.InferenceRequest(id="fresh", tenant_id="acme", prompt="c d", max_tokens=8, priority=0)
        waiting = ip.InferenceRequest(id="waiting", tenant_id="acme", prompt="e f", max_tokens=8, priority=1)
        platform = self._direct([("w", waiting, 0), ("w", retried, 1), ("w", fresh, 0)])
        self.assertEqual(order(platform), ["retried", "fresh", "waiting"])
        self.assertEqual((retried.priority, waiting.priority), (0, 1))

    def test_retry_count_never_changes_the_queue_position(self):
        def r(rid, priority):
            return ip.InferenceRequest(id=rid, tenant_id="acme", prompt="a b", max_tokens=8, priority=priority)
        # A retried priority-1 request does not jump an earlier fresh priority-1 one.
        platform = self._direct([("w", r("fresh", 1), 0), ("w", r("retried", 1), 2)])
        self.assertEqual(order(platform), ["fresh", "retried"])
        # And it does not tie with (or beat) a later fresh priority-0 request.
        platform = self._direct([("w", r("retried", 1), 1), ("w", r("urgent", 0), 0)])
        self.assertEqual(order(platform), ["urgent", "retried"])


class TestRunDoesNotHangWhenAWorkerDiesWithQueuedRequests(unittest.TestCase):
    """A worker that crashes while requests are still queued for it must fail them over."""

    def test_queued_requests_on_a_crashed_worker_are_retried_on_a_healthy_worker(self):
        class CrashOnSecondDecode(ip.FakeModelEngine):
            def __init__(self):
                self.decodes = 0

            def decode_step(self, handle):
                self.decodes += 1
                if self.decodes == 2:
                    raise ip.WorkerError("simulated crash")
                return super().decode_step(handle)

        scheduler = ip.ContinuousBatchingScheduler(max_batch_size=1)
        router = ip.Router()
        platform = ip.ServingPlatform(scheduler=scheduler, router=router, max_retries=1)
        flaky = ip.Worker("flaky", CrashOnSecondDecode())
        healthy = ip.Worker("healthy", ip.FakeModelEngine())
        router.add_route(flaky, 1)
        router.add_route(healthy, 1)
        flaky.kv_pool.acquire(ip.InferenceRequest(id="pin", tenant_id="acme", prompt="pin"))
        for rid in ("a", "b", "c"):  # the shared prompt prefix pins all three to the flaky worker
            worker, _ = platform.submit(ip.InferenceRequest(
                id=rid, tenant_id="acme", prompt="pin", max_tokens=8))
            self.assertIs(flaky, worker)

        real_step = scheduler.step
        calls = []

        def capped_step():
            calls.append(1)
            if len(calls) > 200:
                raise AssertionError("run() did not finish within 200 steps")
            return real_step()

        scheduler.step = capped_step
        completed = platform.run()

        self.assertFalse(flaky.alive)
        self.assertEqual(["a", "b", "c"], sorted(seq.request.id for _, seq in completed))
        self.assertTrue(all(worker is healthy for worker, _ in completed))
        self.assertEqual([1, 1, 1], [seq.retries for _, seq in completed])


class TestCrashMidStepDoesNotDuplicateCompletions(unittest.TestCase):
    """A crash after some sequences finished in the same step must fail only the unfinished ones."""

    class MidStepCrashEngine(ip.ModelEngine):
        def prefill(self, request):
            return {"id": request.id}

        def decode_step(self, handle):
            if handle["id"] == "done":
                return None  # EOS immediately
            if handle["id"] == "boom":
                raise ip.WorkerError("simulated crash")
            return "tok"

    def _setup(self, order):
        scheduler = ip.ContinuousBatchingScheduler(max_batch_size=4)
        worker = ip.Worker("gpu", self.MidStepCrashEngine())
        for rid in order:
            r = ip.InferenceRequest(id=rid, tenant_id="t", prompt="p %s" % rid, max_tokens=4)
            worker.kv_pool.acquire(r)
            scheduler.submit(worker, r)
        return scheduler, worker

    def test_finished_sequence_is_not_also_failed(self):
        scheduler, worker = self._setup(["done", "boom"])
        scheduler.step()
        self.assertEqual(["done"], [s.request.id for _, s in scheduler.completed])
        self.assertEqual(["boom"], [s.request.id for _, s in scheduler.failed])
        self.assertFalse(worker.alive)

    def test_sequences_decoded_before_the_crash_still_fail_with_the_worker(self):
        # "ok" decoded a token before the crash; the worker died, so it fails over too.
        scheduler, worker = self._setup(["done", "ok", "boom", "late"])
        scheduler.step()
        self.assertEqual(["done"], [s.request.id for _, s in scheduler.completed])
        self.assertEqual(["ok", "boom", "late"],
                         [s.request.id for _, s in scheduler.failed])

    def test_crash_before_any_completion_fails_everything_once(self):
        scheduler, worker = self._setup(["boom", "ok"])
        scheduler.step()
        self.assertEqual([], scheduler.completed)
        self.assertEqual(["boom", "ok"], [s.request.id for _, s in scheduler.failed])

    def test_finished_sequence_releases_its_kv_blocks_once(self):
        scheduler, worker = self._setup(["done", "boom"])
        done_key = worker.kv_pool._prefix_key(
            ip.InferenceRequest(id="done", tenant_id="t", prompt="p done", max_tokens=4))
        self.assertIn(done_key, worker.kv_pool._prefix_blocks)
        scheduler.step()
        self.assertNotIn(done_key, worker.kv_pool._prefix_blocks)

    def test_dead_worker_has_no_running_sequences_left(self):
        scheduler, worker = self._setup(["done", "boom"])
        scheduler.step()
        self.assertEqual(0, scheduler.pending_count())


if __name__ == "__main__":
    unittest.main()
