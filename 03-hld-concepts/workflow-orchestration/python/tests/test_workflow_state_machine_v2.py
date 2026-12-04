"""Tests for the v2-realistic WorkflowStateMachine."""

import sys
import os

import pytest

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v2-realistic')))

from workflow_state_machine import WorkflowStateMachine, WorkflowState


def test_full_lifecycle_to_succeeded():
    machine = WorkflowStateMachine()
    machine.create("wf-1")
    assert machine.get("wf-1") == WorkflowState.CREATED
    machine.mark_running("wf-1")
    assert machine.get("wf-1") == WorkflowState.RUNNING
    machine.mark_succeeded("wf-1")
    assert machine.get("wf-1") == WorkflowState.SUCCEEDED


def test_compensating_then_failed():
    machine = WorkflowStateMachine()
    machine.create("wf-2")
    machine.mark_running("wf-2")
    machine.mark_compensating("wf-2")
    assert machine.get("wf-2") == WorkflowState.COMPENSATING
    machine.mark_failed("wf-2")
    assert machine.get("wf-2") == WorkflowState.FAILED


def test_recreate_overwrites_state():
    # Pinned as current behavior: re-creating an existing workflow id
    # silently resets its state to CREATED (plain dict assignment, no guard).
    machine = WorkflowStateMachine()
    machine.create("wf-3")
    machine.mark_running("wf-3")
    machine.create("wf-3")
    assert machine.get("wf-3") == WorkflowState.CREATED


def test_unknown_workflow_get_raises_keyerror():
    # Pinned as current behavior: get() on an unknown id raises KeyError
    # (java returns null instead).
    machine = WorkflowStateMachine()
    with pytest.raises(KeyError):
        machine.get("missing")
