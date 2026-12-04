"""Tests for the v3-production DurableWorkflowOrchestrator."""

import sys
import os

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v3-production')))

from durable_workflow_orchestrator import DurableWorkflowOrchestrator


def test_start_is_idempotent_per_key():
    orch = DurableWorkflowOrchestrator()
    assert orch.start("idem-1", "wf-A") == "wf-A"
    assert orch.start("idem-1", "wf-B") == "wf-A"
    # Pinned as current behavior: the first workflow id keeps winning on
    # later duplicate starts.
    assert orch.start("idem-1", "wf-C") == "wf-A"


def test_distinct_keys_start_distinct_workflows_at_checkpoint_zero():
    orch = DurableWorkflowOrchestrator()
    assert orch.start("idem-1", "wf-A") == "wf-A"
    assert orch.start("idem-2", "wf-B") == "wf-B"
    seen = []
    orch.resume("wf-B", lambda wf_id, cp: seen.append((wf_id, cp)))
    assert seen == [("wf-B", 0)]


def test_resume_passes_stored_checkpoint():
    orch = DurableWorkflowOrchestrator()
    orch.start("idem-1", "wf-A")
    orch.checkpoint("wf-A", 5)
    seen = []
    orch.resume("wf-A", lambda wf_id, cp: seen.append((wf_id, cp)))
    assert seen == [("wf-A", 5)]


def test_resume_unknown_workflow_defaults_to_zero():
    # Pinned as current behavior: resume() on an unknown workflow id invokes
    # the handler with checkpoint 0 (dict.get default).
    orch = DurableWorkflowOrchestrator()
    seen = []
    orch.resume("missing", lambda wf_id, cp: seen.append((wf_id, cp)))
    assert seen == [("missing", 0)]
