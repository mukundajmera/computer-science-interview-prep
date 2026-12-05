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


ft = _load("fine_tuning_pipeline_v3_fair", "../v3-optimized/fine_tuning_pipeline.py")

DATASET = [
    ft.TrainingExample(prompt="reset my password", completion="To reset your password, visit settings."),
]


def config(tenant, name="lora"):
    return ft.JobConfig(tenant_id=tenant, base_model="fake-7b", adapter_name=name, steps=2)


def make():
    return ft.FineTuningPipeline(ft.FakeTrainingBackend(), ft.PassThroughEvalHarness())


class TestFairSchedulingV3(unittest.TestCase):
    def test_tenants_take_turns_instead_of_global_fifo(self):
        pipeline = make()
        for tenant in ("a", "a", "a", "b", "c", "c"):
            pipeline.submit(config(tenant), DATASET)
        order = [job.config.tenant_id for job in pipeline.run_all()]
        self.assertEqual(order, ["a", "b", "c", "a", "c", "a"])

    def test_a_tenants_own_jobs_keep_submit_order(self):
        pipeline = make()
        first = pipeline.submit(config("a", "one"), DATASET)
        second = pipeline.submit(config("a", "two"), DATASET)
        other = pipeline.submit(config("b", "x"), DATASET)
        ran = pipeline.run_all()
        self.assertEqual([j.id for j in ran], [first.id, other.id, second.id])
        self.assertEqual([j.adapter.name for j in ran], ["one", "x", "two"])

    def test_a_tenant_that_requeues_goes_to_the_back(self):
        pipeline = make()
        a1 = pipeline.submit(config("a"), DATASET)
        b1 = pipeline.submit(config("b"), DATASET)
        self.assertEqual(pipeline.run_next().id, a1.id)
        a2 = pipeline.submit(config("a"), DATASET)
        self.assertEqual(pipeline.run_next().id, b1.id)
        self.assertEqual(pipeline.run_next().id, a2.id)

    def test_pending_lists_the_queue_in_submit_order(self):
        pipeline = make()
        jobs = [pipeline.submit(config(t), DATASET) for t in ("a", "a", "b")]
        pipeline.run_next()
        self.assertEqual([j.id for j in pipeline.pending()], [jobs[1].id, jobs[2].id])

    def test_a_failed_job_still_uses_the_tenants_turn(self):
        pipeline = make()
        bad = pipeline.submit(config("a"), [])
        good_a = pipeline.submit(config("a"), DATASET)
        good_b = pipeline.submit(config("b"), DATASET)
        ran = pipeline.run_all()
        self.assertEqual([j.id for j in ran], [bad.id, good_b.id, good_a.id])
        self.assertEqual((bad.state, good_b.state, good_a.state), (ft.FAILED, ft.REGISTERED, ft.REGISTERED))
        self.assertEqual(bad.error, "dataset is empty after curation")

    def test_empty_queue_and_validation_match_v1(self):
        pipeline = make()
        with self.assertRaises(ft.PipelineError) as ctx:
            pipeline.run_next()
        self.assertEqual(str(ctx.exception), "no queued jobs")
        with self.assertRaises(ValueError):
            pipeline.submit(config(""), DATASET)
        self.assertEqual(pipeline.pending(), [])
        with self.assertRaises(ft.PipelineError):
            pipeline.run_next()

    def test_each_tenant_registry_stays_separate(self):
        pipeline = make()
        pipeline.submit(config("a"), DATASET)
        pipeline.submit(config("b"), DATASET)
        pipeline.run_all()
        self.assertEqual(pipeline.registry.active("a").tenant_id, "a")
        self.assertEqual(pipeline.registry.active("b").tenant_id, "b")
        self.assertEqual(pipeline.registry.active("a").version, 1)


if __name__ == "__main__":
    unittest.main()
