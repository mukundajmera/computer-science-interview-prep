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


ip = _load("inference_platform_v1", "../v1-basic/inference_platform.py")


def req(rid, tenant="acme", prompt="hello world", model="fake-7b", max_tokens=8):
    return ip.InferenceRequest(id=rid, tenant_id=tenant, prompt=prompt,
                               model=model, max_tokens=max_tokens)


def make_platform(max_batch_size=2, quota=100, max_retries=1):
    scheduler = ip.ContinuousBatchingScheduler(max_batch_size=max_batch_size)
    router = ip.Router()
    platform = ip.ServingPlatform(scheduler=scheduler, router=router,
                                  quota_capacity=quota, quota_refill=quota,
                                  max_retries=max_retries)
    return platform, router, scheduler


class CrashOnceEngine(ip.ModelEngine):
    """Fails the first prefill (simulated CUDA crash), healthy after."""

    def __init__(self):
        self.prefill_calls = 0
        self._inner = ip.FakeModelEngine()

    def prefill(self, request):
        self.prefill_calls += 1
        if self.prefill_calls == 1:
            raise ip.WorkerError("simulated CUDA crash")
        return self._inner.prefill(request)

    def decode_step(self, handle):
        return self._inner.decode_step(handle)


class TestInferencePlatformV1(unittest.TestCase):
    def test_main_path_continuous_batching_completes_all(self):
        platform, router, scheduler = make_platform(max_batch_size=2)
        worker = ip.Worker("gpu-0", ip.FakeModelEngine())
        router.add_route(worker, 1)
        requests = [req("r%d" % i, prompt="prompt number %d" % i) for i in range(4)]
        for request in requests:
            platform.submit(request)
        completed = platform.run()
        self.assertEqual(4, len(completed))
        by_id = {seq.request.id: seq for _, seq in completed}
        self.assertEqual(set("r%d" % i for i in range(4)), set(by_id))
        for seq in by_id.values():
            # Deterministic fake output, streamed word by word.
            self.assertGreater(len(seq.tokens), 0)
            self.assertEqual(seq.tokens[0], "fake")

    def test_slots_inject_new_requests_as_eos_frees_them(self):
        platform, router, scheduler = make_platform(max_batch_size=2)
        worker = ip.Worker("gpu-0", ip.FakeModelEngine())
        router.add_route(worker, 1)
        for i in range(3):
            platform.submit(req("r%d" % i, prompt="prompt %d" % i))
        scheduler.step()  # injects 2, third waits
        running = sum(len(r) for r in scheduler._running.values())
        self.assertEqual(2, running)
        platform.run()
        self.assertEqual(3, len(scheduler.completed))

    def test_paged_kv_allocates_and_prefix_shares(self):
        pool = ip.KVBlockPool(total_blocks=16)
        r1 = req("a", prompt="shared prefix prompt one")
        r2 = req("b", prompt="shared prefix prompt one")
        blocks1, shared1 = pool.acquire(r1)
        blocks2, shared2 = pool.acquire(r2)
        self.assertGreater(blocks1, 0)
        self.assertFalse(shared1)
        self.assertEqual(0, blocks2)   # same prefix: no new blocks
        self.assertTrue(shared2)
        pool.release(r1)
        pool.release(r2)

    def test_tenant_quota_rejects_over_limit(self):
        platform, router, _ = make_platform(quota=2)
        worker = ip.Worker("gpu-0", ip.FakeModelEngine())
        router.add_route(worker, 1)
        platform.submit(req("r1", tenant="small"))
        platform.submit(req("r2", tenant="small"))
        with self.assertRaises(ip.QuotaExceeded):
            platform.submit(req("r3", tenant="small"))
        platform.submit(req("r4", tenant="other-tenant"))  # separate bucket

    def test_failure_path_worker_crash_retries_on_healthy_worker(self):
        platform, router, scheduler = make_platform(max_retries=1)
        flaky = ip.Worker("gpu-flaky", CrashOnceEngine())
        healthy = ip.Worker("gpu-ok", ip.FakeModelEngine())
        router.add_route(flaky, 1)
        router.add_route(healthy, 1)
        # Route r1 to the flaky worker explicitly via prefix pinning:
        flaky.kv_pool.acquire(req("pinned"))
        request = req("pinned")  # same prefix key pins the route
        platform.submit(request)
        completed = platform.run()
        self.assertEqual(1, len(completed))
        worker, seq = completed[0]
        self.assertIs(healthy, worker)
        self.assertEqual(1, seq.retries)
        self.assertFalse(flaky.alive)
        self.assertEqual(["fake"], seq.tokens[:1])

    def test_failure_exhausting_retries_raises(self):
        platform, router, scheduler = make_platform(max_retries=0)
        worker = ip.Worker("gpu-flaky", CrashOnceEngine())
        router.add_route(worker, 1)
        worker.kv_pool.acquire(req("pinned"))
        platform.submit(req("pinned"))
        with self.assertRaises(ip.WorkerError):
            platform.run()

    def test_canary_weights_route_deterministically(self):
        router = ip.Router()
        stable = ip.Worker("stable", ip.FakeModelEngine())
        canary = ip.Worker("canary", ip.FakeModelEngine())
        router.add_route(stable, 99)
        router.add_route(canary, 1)
        picks = {"stable": 0, "canary": 0}
        for i in range(200):
            worker = router.route(req("canary-r%d" % i))
            picks[worker.name] += 1
        self.assertEqual(200, picks["stable"] + picks["canary"])
        # 99/1 split: the stable worker gets the clear majority.
        self.assertGreater(picks["stable"], 150)
        self.assertLess(picks["canary"], 50)
        # Deterministic: the same request id always routes the same way.
        first = router.route(req("canary-fixed-id"))
        for _ in range(5):
            self.assertIs(first, router.route(req("canary-fixed-id")))

    def test_validation(self):
        with self.assertRaises(ValueError):
            ip.ContinuousBatchingScheduler(max_batch_size=0)
        with self.assertRaises(ValueError):
            ip.KVBlockPool(total_blocks=0)
        platform, router, _ = make_platform()
        router.add_route(ip.Worker("gpu-0", ip.FakeModelEngine()), 1)
        with self.assertRaises(ValueError):
            platform.submit(req("bad", prompt=""))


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


if __name__ == '__main__':
    unittest.main()
