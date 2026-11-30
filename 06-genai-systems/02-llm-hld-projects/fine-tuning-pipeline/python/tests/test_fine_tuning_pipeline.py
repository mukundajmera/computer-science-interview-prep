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


ft = _load("fine_tuning_pipeline_v1", "../v1-basic/fine_tuning_pipeline.py")


def make_pipeline(backend=None):
    return ft.FineTuningPipeline(
        backend=backend if backend is not None else ft.FakeTrainingBackend(),
        harness=ft.PassThroughEvalHarness())


def config(tenant="acme", name="support-lora", threshold=0.5, steps=4,
           gpu_hours=0.25):
    return ft.JobConfig(tenant_id=tenant, base_model="fake-7b",
                        adapter_name=name, steps=steps,
                        gpu_hours_per_step=gpu_hours,
                        eval_threshold=threshold)


DATASET = [
    ft.TrainingExample(prompt="reset my password", completion="To reset your password, visit settings."),
    ft.TrainingExample(prompt="refund my order", completion="A refund for the order takes 3 days."),
    ft.TrainingExample(prompt="track my package", completion="Track the package with the shipment id."),
]


class FailingBackend(ft.TrainingBackend):
    def train(self, config, dataset, checkpoint):
        raise ft.PipelineError("training cluster unreachable")


class TestFineTuningPipelineV1(unittest.TestCase):
    def test_main_path_queued_to_registered_with_hot_swap(self):
        pipeline = make_pipeline()
        job = pipeline.submit(config(), DATASET)
        self.assertEqual(ft.QUEUED, job.state)
        self.assertEqual([job], pipeline.pending())

        ran = pipeline.run_next()
        self.assertEqual(ft.REGISTERED, ran.state)
        self.assertIsNone(ran.error)
        # Checkpoints were recorded for every step.
        self.assertEqual([0, 1, 2, 3], pipeline.checkpoints.checkpoints(ran.id))
        # GPU-hour costing: steps * hours_per_step.
        self.assertEqual(4 * 0.25, ran.gpu_hours)
        # Registered adapter is the tenant's active one (hot-swap target).
        active = pipeline.registry.active("acme")
        self.assertIsNotNone(active)
        self.assertEqual("support-lora", active.name)
        self.assertEqual(1, active.version)
        self.assertEqual(ran.adapter, active)

    def test_eval_gate_registers_better_adapter_and_rolls_back(self):
        good = DATASET
        # A passing-but-worse run: one of two examples scores (0.5 == gate).
        worse = [ft.TrainingExample(prompt="reset my password",
                                    completion="To reset your password, visit settings."),
                 ft.TrainingExample(prompt="hello there",
                                    completion="Completely unrelated output.")]
        pipeline = make_pipeline()
        pipeline.submit(config(), good)
        pipeline.run_all()
        self.assertEqual(1.0, pipeline.registry.active("acme").eval_score)

        second = pipeline.submit(config(), worse)
        pipeline.run_all()
        self.assertEqual(ft.REGISTERED, second.state)
        self.assertEqual(2, pipeline.registry.active("acme").version)

        # Rollback restores version 1.
        restored = pipeline.registry.rollback("acme")
        self.assertEqual(1, restored.version)
        self.assertEqual(1, pipeline.registry.active("acme").version)

    def test_failure_path_eval_gate_keeps_previous_active_adapter(self):
        pipeline = make_pipeline()
        pipeline.submit(config(), DATASET)
        pipeline.run_all()
        self.assertEqual(1, pipeline.registry.active("acme").version)

        # A run whose eval score (0.0) misses the gate fails and must not
        # hot-swap: the tenant keeps the last good adapter.
        bad = [ft.TrainingExample(prompt="hello there",
                                  completion="Completely unrelated output.")]
        job = pipeline.submit(config(), bad)
        pipeline.run_next()
        self.assertEqual(ft.FAILED, job.state)
        self.assertIn("eval gate failed", job.error)
        self.assertEqual(1, pipeline.registry.active("acme").version)
        self.assertEqual(1, len(pipeline.registry.versions("acme")))

    def test_failure_path_backend_error_marks_job_failed(self):
        pipeline = make_pipeline(backend=FailingBackend())
        job = pipeline.submit(config(), DATASET)
        pipeline.run_next()
        self.assertEqual(ft.FAILED, job.state)
        self.assertEqual("training cluster unreachable", job.error)
        self.assertIsNone(pipeline.registry.active("acme"))

    def test_tenant_isolation(self):
        pipeline = make_pipeline()
        pipeline.submit(config(tenant="acme", name="a1"), DATASET)
        pipeline.submit(config(tenant="globex", name="g1"), DATASET)
        pipeline.run_all()
        self.assertEqual("a1", pipeline.registry.active("acme").name)
        self.assertEqual("g1", pipeline.registry.active("globex").name)
        self.assertIsNone(pipeline.registry.active("initech"))

    def test_curation_dedupes_and_drops_incomplete(self):
        curator = ft.DataCurator()
        raw = DATASET + [DATASET[0], ft.TrainingExample(prompt="", completion="x"),
                         ft.TrainingExample(prompt="y", completion="")]
        curated = curator.curate(raw)
        self.assertEqual(len(DATASET), len(curated))

    def test_fifo_scheduling_order(self):
        pipeline = make_pipeline()
        j1 = pipeline.submit(config(name="first"), DATASET)
        j2 = pipeline.submit(config(name="second"), DATASET)
        ran = pipeline.run_all()
        self.assertEqual([j1, j2], ran)
        self.assertEqual(2, pipeline.registry.active("acme").version)

    def test_validation_and_empty_queue(self):
        pipeline = make_pipeline()
        with self.assertRaises(ft.PipelineError):
            pipeline.run_next()
        with self.assertRaises(ValueError):
            pipeline.submit(config(steps=0), DATASET)
        with self.assertRaises(ValueError):
            pipeline.submit(config(tenant=""), DATASET)


if __name__ == '__main__':
    unittest.main()
