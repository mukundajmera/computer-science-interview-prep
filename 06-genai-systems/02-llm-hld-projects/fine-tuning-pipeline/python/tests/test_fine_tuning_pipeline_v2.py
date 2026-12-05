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


ft = _load("fine_tuning_pipeline_v2_resume", "../v2-extended/fine_tuning_pipeline.py")

DATASET = [
    ft.TrainingExample(prompt="reset my password", completion="To reset your password, visit settings."),
    ft.TrainingExample(prompt="refund my order", completion="A refund for the order takes 3 days."),
]


def config(steps=5, max_retries=2, threshold=0.5, tenant="acme"):
    return ft.JobConfig(tenant_id=tenant, base_model="fake-7b", adapter_name="lora",
                        steps=steps, gpu_hours_per_step=0.25,
                        eval_threshold=threshold, max_retries=max_retries)


def run(fail_plan, **kwargs):
    pipeline = ft.FineTuningPipeline(ft.FakeTrainingBackend(fail_plan), ft.PassThroughEvalHarness())
    job = pipeline.submit(config(**kwargs), DATASET)
    pipeline.run_next()
    return pipeline, job


class TestResumeFromCheckpointV2(unittest.TestCase):
    def test_a_clean_run_has_one_attempt_and_no_resume(self):
        pipeline, job = run([])
        self.assertEqual((job.state, job.attempts, job.resumed_from), (ft.REGISTERED, 1, []))
        self.assertEqual(pipeline.checkpoints.checkpoints(job.id), [0, 1, 2, 3, 4])

    def test_a_node_loss_resumes_after_the_last_checkpoint(self):
        pipeline, job = run([3])
        self.assertEqual(job.state, ft.REGISTERED)
        self.assertEqual((job.attempts, job.resumed_from), (2, [3]))
        # Steps 0-2 were not redone: each checkpoint appears once.
        self.assertEqual(pipeline.checkpoints.checkpoints(job.id), [0, 1, 2, 3, 4])
        self.assertEqual(job.gpu_hours, 1.25)

    def test_a_loss_before_any_checkpoint_restarts_at_step_zero(self):
        pipeline, job = run([0])
        self.assertEqual((job.state, job.attempts, job.resumed_from), (ft.REGISTERED, 2, [0]))
        self.assertEqual(pipeline.checkpoints.checkpoints(job.id), [0, 1, 2, 3, 4])

    def test_two_losses_use_both_retries(self):
        pipeline, job = run([1, 3])
        self.assertEqual((job.state, job.attempts, job.resumed_from), (ft.REGISTERED, 3, [1, 3]))
        self.assertEqual(pipeline.checkpoints.checkpoints(job.id), [0, 1, 2, 3, 4])

    def test_running_out_of_retries_fails_the_job_and_keeps_the_old_adapter(self):
        pipeline = ft.FineTuningPipeline(ft.FakeTrainingBackend(), ft.PassThroughEvalHarness())
        pipeline.submit(config(), DATASET)
        good = pipeline.run_next().adapter
        pipeline._backend = ft.FakeTrainingBackend([2, 2, 2])
        job = pipeline.submit(config(), DATASET)
        pipeline.run_next()
        self.assertEqual(job.state, ft.FAILED)
        self.assertEqual(job.error, "training failed after 3 attempts: trainer node lost at step 2")
        self.assertEqual(job.attempts, 3)
        self.assertIsNone(job.adapter)
        self.assertIs(pipeline.registry.active("acme"), good)

    def test_zero_retries_fails_on_the_first_loss(self):
        _, job = run([1], max_retries=0)
        self.assertEqual(job.state, ft.FAILED)
        self.assertEqual(job.error, "training failed after 1 attempts: trainer node lost at step 1")

    def test_other_errors_are_not_retried(self):
        pipeline = ft.FineTuningPipeline(ft.FakeTrainingBackend(), ft.PassThroughEvalHarness())
        job = pipeline.submit(config(), [])
        pipeline.run_next()
        self.assertEqual((job.state, job.attempts), (ft.FAILED, 1))
        self.assertEqual(job.error, "dataset is empty after curation")

    def test_a_failed_eval_gate_is_not_retried_either(self):
        _, job = run([], threshold=1.5)
        self.assertEqual(job.state, ft.FAILED)
        self.assertEqual((job.attempts, job.resumed_from), (1, []))
        self.assertEqual(job.error, "eval gate failed: score 1.000 below threshold 1.500")

    def test_max_retries_must_not_be_negative(self):
        pipeline = ft.FineTuningPipeline(ft.FakeTrainingBackend(), ft.PassThroughEvalHarness())
        with self.assertRaises(ValueError) as ctx:
            pipeline.submit(config(max_retries=-1), DATASET)
        self.assertEqual(str(ctx.exception), "max_retries cannot be negative")
        self.assertEqual(config().max_retries, 2)

    def test_the_queue_is_still_fifo_and_pending_lists_it(self):
        pipeline = ft.FineTuningPipeline(ft.FakeTrainingBackend([1]), ft.PassThroughEvalHarness())
        first = pipeline.submit(config(tenant="a"), DATASET)
        second = pipeline.submit(config(tenant="b"), DATASET)
        self.assertEqual([j.id for j in pipeline.pending()], [first.id, second.id])
        ran = pipeline.run_all()
        self.assertEqual([j.id for j in ran], [first.id, second.id])
        self.assertEqual((first.attempts, second.attempts), (2, 1))
        self.assertEqual(pipeline.pending(), [])

    def test_default_retries_allow_two_resumes_and_not_three(self):
        def run_default(plan):
            pipeline = ft.FineTuningPipeline(ft.FakeTrainingBackend(plan), ft.PassThroughEvalHarness())
            job = pipeline.submit(ft.JobConfig(tenant_id="a", base_model="m", adapter_name="x", steps=5), DATASET)
            pipeline.run_next()
            return job
        self.assertEqual(run_default([1, 2]).state, ft.REGISTERED)
        self.assertEqual(run_default([1, 2, 3]).state, ft.FAILED)

    def test_trainer_error_is_a_pipeline_error_and_the_plan_is_copied(self):
        self.assertTrue(issubclass(ft.TransientTrainerError, ft.PipelineError))
        plan = [3]
        backend = ft.FakeTrainingBackend(plan)
        pipeline = ft.FineTuningPipeline(backend, ft.PassThroughEvalHarness())
        pipeline.submit(config(), DATASET)
        pipeline.run_next()
        self.assertEqual(plan, [3])

    def test_the_backend_starts_at_step_zero_by_default(self):
        calls = []
        facts = ft.FakeTrainingBackend().train(config(steps=3), DATASET, checkpoint=calls.append)
        self.assertEqual(calls, [0, 1, 2])
        self.assertEqual(facts["examples"], 2)
        import inspect
        self.assertEqual(inspect.signature(ft.TrainingBackend.train).parameters["start_step"].default, 0)


if __name__ == "__main__":
    unittest.main()
