"""
LoRA Fine-Tuning Pipeline - v2-extended: resume training from the last checkpoint.

The smallest in-memory version of the pipeline in DESIGN.md:

    raw data -> curation -> scheduler (FIFO) -> training
             -> checkpointing -> eval gate -> registry (hot-swap)
             -> rollback on failure

State machine (DESIGN.md Diagram 3): Queued -> Training -> Evaluating
-> Registered, with Failed on any stage error and Rolled-Back available
from the registry.

Every heavyweight call (the training backend, the eval harness) sits
behind a small interface, and the bundled implementations are
deterministic fakes: no network, no provider SDK, no GPU, standard
library only, Python 3.8-safe. The fakes make no quality claims; they
exist so scheduling, checkpointing, eval gating, registration,
hot-swap, rollback, GPU-hour costing and tenant isolation are
executable and testable offline. Nothing here trains a real model.

v2 adds ONE capability over v1: when the trainer fails with a
TransientTrainerError (a node loss), the pipeline retries up to
JobConfig.max_retries times and resumes from the step after the last
recorded checkpoint instead of restarting at step 0 (DESIGN.md: "a node
failure resumes from the last snapshot instead of restarting"). Any
other PipelineError still fails the job at once. Known limit: GPU hours
are still steps * gpu_hours_per_step, so work lost between the last
checkpoint and the failure is not billed twice.
"""

import time
import uuid
from abc import ABC, abstractmethod
from dataclasses import dataclass, field
from typing import Any, Callable, Dict, List, Optional

# Job states (DESIGN.md Diagram 3, plus the failure state).
QUEUED = "Queued"
TRAINING = "Training"
EVALUATING = "Evaluating"
REGISTERED = "Registered"
FAILED = "Failed"


class PipelineError(Exception):
    """A pipeline stage failed; the job transitions to Failed."""


class TransientTrainerError(PipelineError):
    """The trainer node failed mid-run; the job may resume from a checkpoint."""


@dataclass
class TrainingExample:
    """One curated training example."""
    prompt: str
    completion: str
    metadata: Dict[str, Any] = field(default_factory=dict)


@dataclass
class JobConfig:
    """What one fine-tuning run should do."""
    tenant_id: str
    base_model: str
    adapter_name: str
    steps: int = 10
    gpu_hours_per_step: float = 0.0
    eval_threshold: float = 0.5  # minimum eval score to pass the gate
    max_retries: int = 2  # resumes allowed after a TransientTrainerError


@dataclass
class Adapter:
    """A trained adapter artifact (fake weights: a version tag)."""
    name: str
    version: int
    tenant_id: str
    base_model: str
    eval_score: float
    gpu_hours: float


@dataclass
class Job:
    """One scheduled fine-tuning job and its lifecycle."""
    id: str
    config: JobConfig
    dataset: List[TrainingExample]
    state: str = QUEUED
    error: Optional[str] = None
    adapter: Optional[Adapter] = None
    gpu_hours: float = 0.0
    attempts: int = 0
    resumed_from: List[int] = field(default_factory=list)  # start step of each resume


# --- Stage interfaces (fakes are deterministic, offline) ---------------------


class TrainingBackend(ABC):
    """Training cluster interface."""

    @abstractmethod
    def train(self, config: JobConfig, dataset: List[TrainingExample],
              checkpoint: Callable[[int], None],
              start_step: int = 0) -> Dict[str, Any]:
        """Runs training from start_step; returns run facts (must include 'eval_score')."""


class EvalHarness(ABC):
    """Evaluation harness interface."""

    @abstractmethod
    def evaluate(self, config: JobConfig, run_facts: Dict[str, Any]) -> float:
        """Returns an eval score in [0, 1] for the eval gate."""


# --- In-memory stages --------------------------------------------------------


class DataCurator:
    """Deduplicates and validates raw examples before scheduling."""

    def curate(self, raw: List[TrainingExample]) -> List[TrainingExample]:
        seen = set()
        curated = []
        for example in raw:
            if not example.prompt or not example.completion:
                continue
            key = (example.prompt, example.completion)
            if key in seen:
                continue
            seen.add(key)
            curated.append(example)
        return curated


class FakeTrainingBackend(TrainingBackend):
    """
    Fake trainer: a deterministic run whose eval score is the fraction
    of dataset examples whose completion contains the prompt's last
    word (a wiring signal only, not a quality claim). Calls the
    checkpoint callback every step. ``fail_plan`` lists steps at which
    the trainer "loses its node" once, before that step's checkpoint.
    """

    def __init__(self, fail_plan: Optional[List[int]] = None) -> None:
        self._fail_plan = list(fail_plan or [])

    def train(self, config: JobConfig, dataset: List[TrainingExample],
              checkpoint: Callable[[int], None],
              start_step: int = 0) -> Dict[str, Any]:
        if not dataset:
            raise PipelineError("dataset is empty after curation")
        for step in range(start_step, config.steps):
            if step in self._fail_plan:
                self._fail_plan.remove(step)
                raise TransientTrainerError("trainer node lost at step %d" % step)
            checkpoint(step)
        hits = sum(
            1 for ex in dataset
            if ex.prompt.split() and ex.prompt.split()[-1].lower() in ex.completion.lower()
        )
        return {"eval_score": hits / len(dataset), "examples": len(dataset)}


class PassThroughEvalHarness(EvalHarness):
    """Fake eval: reads the score the backend reported."""

    def evaluate(self, config: JobConfig, run_facts: Dict[str, Any]) -> float:
        return float(run_facts.get("eval_score", 0.0))


class CheckpointStore:
    """In-memory checkpoint log per job; the rollback anchor."""

    def __init__(self) -> None:
        self._checkpoints: Dict[str, List[int]] = {}

    def record(self, job_id: str, step: int) -> None:
        self._checkpoints.setdefault(job_id, []).append(step)

    def checkpoints(self, job_id: str) -> List[int]:
        return list(self._checkpoints.get(job_id, []))


class AdapterRegistry:
    """
    Versioned adapter registry with per-tenant isolation, hot-swap and
    rollback. ``active`` returns the tenant's live adapter; ``register``
    hot-swaps it; ``rollback`` restores the previous version.
    """

    def __init__(self) -> None:
        self._adapters: Dict[str, List[Adapter]] = {}  # tenant -> versions

    def register(self, adapter: Adapter) -> None:
        versions = self._adapters.setdefault(adapter.tenant_id, [])
        versions.append(adapter)

    def active(self, tenant_id: str) -> Optional[Adapter]:
        versions = self._adapters.get(tenant_id, [])
        return versions[-1] if versions else None

    def versions(self, tenant_id: str) -> List[Adapter]:
        return list(self._adapters.get(tenant_id, []))

    def rollback(self, tenant_id: str) -> Optional[Adapter]:
        """Removes the active version, restoring the previous one."""
        versions = self._adapters.get(tenant_id, [])
        if len(versions) < 2:
            raise PipelineError("nothing to roll back to")
        versions.pop()
        return versions[-1]


class FineTuningPipeline:
    """
    Control plane: curate -> schedule -> run jobs through the state
    machine, with checkpointing, an eval gate, registration, hot-swap
    and GPU-hour costing. FIFO scheduler, one job at a time.
    """

    def __init__(self, backend: TrainingBackend, harness: EvalHarness,
                 registry: Optional[AdapterRegistry] = None,
                 curator: Optional[DataCurator] = None,
                 clock: Callable[[], float] = time.monotonic):
        self._backend = backend
        self._harness = harness
        self.registry = registry if registry is not None else AdapterRegistry()
        self._curator = curator if curator is not None else DataCurator()
        self.checkpoints = CheckpointStore()
        self._clock = clock
        self._queue: List[Job] = []
        self._jobs: Dict[str, Job] = {}

    def submit(self, config: JobConfig,
               raw_dataset: List[TrainingExample]) -> Job:
        """Curates the dataset and enqueues the job as Queued."""
        if not config.tenant_id or not config.adapter_name or not config.base_model:
            raise ValueError("tenant_id, adapter_name and base_model are required")
        if config.steps <= 0:
            raise ValueError("steps must be positive")
        if config.gpu_hours_per_step < 0:
            raise ValueError("gpu_hours_per_step cannot be negative")
        if config.max_retries < 0:
            raise ValueError("max_retries cannot be negative")
        job = Job(id=uuid.uuid4().hex, config=config,
                  dataset=self._curator.curate(raw_dataset))
        self._queue.append(job)
        self._jobs[job.id] = job
        return job

    def pending(self) -> List[Job]:
        return list(self._queue)

    def run_next(self) -> Job:
        """
        Runs the oldest queued job through Training -> Evaluating ->
        Registered. Any stage error transitions the job to Failed with
        the error recorded; a failed eval gate leaves the tenant's
        active adapter untouched (implicit rollback).
        """
        if not self._queue:
            raise PipelineError("no queued jobs")
        job = self._queue.pop(0)
        config = job.config
        try:
            job.state = TRAINING
            job.gpu_hours = config.steps * config.gpu_hours_per_step
            start_step = 0
            while True:
                job.attempts += 1
                try:
                    run_facts = self._backend.train(
                        config, job.dataset,
                        checkpoint=lambda step: self.checkpoints.record(job.id, step),
                        start_step=start_step)
                    break
                except TransientTrainerError as exc:
                    if job.attempts > config.max_retries:
                        raise PipelineError("training failed after %d attempts: %s"
                                            % (job.attempts, exc))
                    done = self.checkpoints.checkpoints(job.id)
                    start_step = done[-1] + 1 if done else 0
                    job.resumed_from.append(start_step)

            job.state = EVALUATING
            score = self._harness.evaluate(config, run_facts)
            if score < config.eval_threshold:
                raise PipelineError(
                    "eval gate failed: score %.3f below threshold %.3f"
                    % (score, config.eval_threshold))

            version = len(self.registry.versions(config.tenant_id)) + 1
            adapter = Adapter(name=config.adapter_name, version=version,
                              tenant_id=config.tenant_id,
                              base_model=config.base_model,
                              eval_score=score, gpu_hours=job.gpu_hours)
            self.registry.register(adapter)  # hot-swap: becomes active
            job.adapter = adapter
            job.state = REGISTERED
        except PipelineError as exc:
            job.state = FAILED
            job.error = str(exc)
        return job

    def run_all(self) -> List[Job]:
        """Drains the queue FIFO; returns the jobs in run order."""
        ran = []
        while self._queue:
            ran.append(self.run_next())
        return ran

    def get(self, job_id: str) -> Job:
        return self._jobs[job_id]
