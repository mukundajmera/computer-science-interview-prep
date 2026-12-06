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



ip = _load("inference_platform_v3_autoscale", "../v3-optimized/inference_platform.py")


def req(rid):
    return ip.InferenceRequest(id=rid, tenant_id="acme", prompt="prompt for " + rid, max_tokens=8)


def make(depth=2, max_workers=4, workers=1):
    router = ip.Router()
    platform = ip.ServingPlatform(scheduler=ip.ContinuousBatchingScheduler(max_batch_size=2), router=router)
    for n in range(workers):
        router.add_route(ip.Worker("gpu-%d" % n, ip.FakeModelEngine()), 1)
    built = []

    def factory(name):
        built.append(name)
        return ip.Worker(name, ip.FakeModelEngine())

    scaler = ip.QueueDepthAutoscaler(factory, scale_out_depth=depth, max_workers=max_workers)
    return platform, scaler, built


def fill(platform, count, prefix="q"):
    for n in range(count):
        platform.submit(req("%s%d" % (prefix, n)))


class TestAutoscalerV3(unittest.TestCase):
    def test_no_scale_out_at_or_below_the_threshold(self):
        platform, scaler, built = make(depth=2)
        fill(platform, 2)  # 2 pending, 1 live worker: 2 <= 2 * 1
        self.assertIsNone(scaler.evaluate(platform))
        self.assertEqual((built, scaler.scale_outs), ([], 0))

    def test_scale_out_just_above_the_threshold(self):
        platform, scaler, built = make(depth=2)
        fill(platform, 3)  # 3 > 2 * 1
        worker = scaler.evaluate(platform)
        self.assertEqual(worker.name, "auto-1")
        self.assertEqual((built, scaler.scale_outs), (["auto-1"], 1))
        self.assertEqual(len(platform.router._routes), 2)

    def test_the_threshold_scales_with_the_live_worker_count(self):
        platform, scaler, built = make(depth=2)
        fill(platform, 3)
        scaler.evaluate(platform)          # now 2 live workers
        self.assertIsNone(scaler.evaluate(platform))   # 3 <= 2 * 2
        fill(platform, 2, "more")          # 5 pending > 4
        self.assertEqual(scaler.evaluate(platform).name, "auto-2")
        self.assertEqual(built, ["auto-1", "auto-2"])

    def test_one_worker_per_call_and_a_hard_cap(self):
        platform, scaler, built = make(depth=1, max_workers=2)
        fill(platform, 6)
        self.assertEqual(scaler.evaluate(platform).name, "auto-1")
        self.assertIsNone(scaler.evaluate(platform))  # 2 live = max_workers
        self.assertEqual(built, ["auto-1"])

    def test_dead_workers_are_not_counted_as_live(self):
        platform, scaler, built = make(depth=2, max_workers=2, workers=2)
        platform.router._routes[1][0].alive = False
        fill(platform, 3)  # 3 > 2 * 1 live
        self.assertEqual(scaler.evaluate(platform).name, "auto-1")

    def test_an_empty_queue_never_scales_even_with_no_live_workers(self):
        platform, scaler, built = make(depth=1, workers=1)
        platform.router._routes[0][0].alive = False
        self.assertIsNone(scaler.evaluate(platform))
        with self.assertRaises(ip.PlatformError):
            platform.submit(req("lost"))

    def test_a_request_routed_after_scale_out_can_land_on_the_new_worker(self):
        platform, scaler, _ = make(depth=1)
        fill(platform, 3)
        new = scaler.evaluate(platform)
        rid = next("n%d" % n for n in range(50)
                   if int(hashlib.sha256(("n%d" % n).encode("utf-8")).hexdigest(), 16) % 2 == 1)
        worker, _ = platform.submit(req(rid))
        self.assertIs(worker, new)
        self.assertEqual(len(platform.run()), 4)

    def test_validation(self):
        for kwargs, text in (({"scale_out_depth": 0}, "scale_out_depth must be positive"),
                             ({"max_workers": 0}, "max_workers must be positive")):
            with self.assertRaises(ValueError) as ctx:
                ip.QueueDepthAutoscaler(lambda name: None, **kwargs)
            self.assertEqual(str(ctx.exception), text)
        defaults = ip.QueueDepthAutoscaler(lambda name: None)
        self.assertEqual((defaults.scale_out_depth, defaults.max_workers), (4, 4))

    def test_the_new_worker_joins_the_router_with_weight_one(self):
        platform, scaler, _ = make(depth=2)
        fill(platform, 3)
        new = scaler.evaluate(platform)
        self.assertEqual(platform.router._routes[-1], (new, 1))

    def test_running_requests_count_toward_the_depth(self):
        platform, scaler, _ = make(depth=2)
        fill(platform, 3)
        platform.scheduler.step()  # batch of 2 is running, 1 is still waiting
        self.assertEqual(platform.scheduler.pending_count(), 3)
        self.assertEqual(scaler.evaluate(platform).name, "auto-1")

    def test_a_cap_of_one_scales_out_only_while_no_worker_is_live(self):
        platform, scaler, built = make(depth=1, max_workers=1, workers=1)
        fill(platform, 5)
        self.assertIsNone(scaler.evaluate(platform))  # 1 live, cap 1
        platform.router._routes[0][0].alive = False
        worker = scaler.evaluate(platform)  # 0 live < 1
        self.assertEqual(worker.name, "auto-1")
        self.assertIsNone(scaler.evaluate(platform))  # the new worker is live now

    def test_one_pending_request_and_no_live_worker_scales_out_below_the_depth(self):
        platform, scaler, built = make(depth=4, workers=1)
        fill(platform, 1)
        platform.router._routes[0][0].alive = False
        worker = scaler.evaluate(platform)  # depth 1 is below scale_out_depth 4
        self.assertEqual((worker.name, built), ("auto-1", ["auto-1"]))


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
