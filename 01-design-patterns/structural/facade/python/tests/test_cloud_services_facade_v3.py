import dataclasses
import importlib.util
from pathlib import Path

import pytest

PATTERN_DIR = Path(__file__).resolve().parents[2]


def load_module(name: str, rel_path: str):
    spec = importlib.util.spec_from_file_location(name, PATTERN_DIR / rel_path)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module


cloud = load_module("cloud_services_facade_v3", "python/v3-advanced/cloud_services_facade.py")


def make_facade():
    compute = cloud.ComputeService()
    facade = cloud.CloudDeploymentFacade(
        cloud.ObjectStorageService(), compute, cloud.QueueService(), cloud.MonitoringService())
    return facade, compute


def test_deploy_service_coordinates_all_four_subsystems():
    facade, compute = make_facade()
    summary = facade.deploy_service("feed-api", "build/feed-api.zip", 2)
    assert summary.artifact_uri == "s3://deployments/feed-api/feed-api.zip"
    assert summary.instance_ids == ["vm-feed-api-1", "vm-feed-api-2"]
    assert summary.queue_name == "queue-feed-api"
    assert summary.dashboard_url == "/dashboards/feed-api"
    assert compute.running_instances == summary.instance_ids


def test_artifact_uri_uses_only_the_file_name():
    facade, _ = make_facade()
    assert facade.deploy_service("svc", "a/b/c/app.tar", 1).artifact_uri == "s3://deployments/svc/app.tar"


def test_rollback_stops_only_that_deployments_instances():
    facade, compute = make_facade()
    first = facade.deploy_service("feed-api", "feed.zip", 2)
    facade.deploy_service("search-api", "search.zip", 1)
    stopped = facade.rollback(first)
    assert stopped == ["vm-feed-api-1", "vm-feed-api-2"]
    assert compute.running_instances == ["vm-search-api-1"]


def test_rollback_twice_is_harmless():
    facade, compute = make_facade()
    summary = facade.deploy_service("svc", "a.zip", 1)
    facade.rollback(summary)
    assert facade.rollback(summary) == ["vm-svc-1"]
    assert compute.running_instances == []


def test_empty_service_name_is_rejected_before_any_subsystem_runs():
    facade, compute = make_facade()
    with pytest.raises(ValueError, match="service_name is required"):
        facade.deploy_service("", "a.zip", 1)
    assert compute.running_instances == []


def test_missing_artifact_path_is_rejected_before_instances_start():
    facade, compute = make_facade()
    with pytest.raises(ValueError, match="artifact_path is required"):
        facade.deploy_service("svc", "", 1)
    assert compute.running_instances == []


def test_non_positive_worker_count_is_rejected():
    facade, compute = make_facade()
    with pytest.raises(ValueError, match="worker_count must be positive"):
        facade.deploy_service("svc", "a.zip", 0)
    assert compute.running_instances == []


def test_summary_is_immutable():
    facade, _ = make_facade()
    summary = facade.deploy_service("svc", "a.zip", 1)
    with pytest.raises(dataclasses.FrozenInstanceError):
        summary.queue_name = "other"
