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


cloud_v3 = load_module("cloud_resource_factory_v3", "python/v3-advanced/cloud_resource_factory.py")


def test_aws_family_creates_working_resources():
    aws = cloud_v3.CloudProviderRegistry.get_factory("aws")
    assert aws.get_provider() == "AWS"
    vm = aws.create_compute()
    assert vm.get_status() == "STOPPED"
    assert vm.launch("m5.large") == "aws-ec2-m5.large-launched"
    assert vm.get_status() == "RUNNING"
    storage = aws.create_storage()
    storage.put_object("bucket", "k", b"data")
    assert storage.get_object("bucket", "k") == b"data"
    vault = aws.create_key_vault()
    vault.set_secret("db_pass", "s3cret")
    assert vault.get_secret("db_pass") == "s3cret"


def test_gcp_family_uses_its_own_status_vocabulary():
    gcp = cloud_v3.CloudProviderRegistry.get_factory("gcp")
    assert gcp.get_provider() == "GCP"
    vm = gcp.create_compute()
    assert vm.get_status() == "TERMINATED"
    assert vm.launch("n2-standard") == "gcp-gce-n2-standard-provisioned"
    assert vm.get_status() == "ACTIVE"


def test_missing_keys_return_none_and_buckets_are_separate():
    aws = cloud_v3.CloudProviderRegistry.get_factory("aws")
    storage = aws.create_storage()
    storage.put_object("a", "k", b"1")
    assert storage.get_object("b", "k") is None
    assert aws.create_key_vault().get_secret("nope") is None


def test_registry_is_case_insensitive_and_rejects_unknown_names():
    assert cloud_v3.CloudProviderRegistry.get_factory("AWS").get_provider() == "AWS"
    with pytest.raises(ValueError, match="Unknown cloud provider"):
        cloud_v3.CloudProviderRegistry.get_factory("azure_not_registered")


def test_register_adds_a_provider_and_is_cleaned_up():
    registry = cloud_v3.CloudProviderRegistry
    saved = dict(registry._factories)
    try:
        registry.register("Edge", cloud_v3.GcpCloudFactory())
        assert registry.get_factory("edge").get_provider() == "GCP"
    finally:
        registry._factories.clear()
        registry._factories.update(saved)
    with pytest.raises(ValueError):
        registry.get_factory("edge")


def test_each_factory_call_creates_independent_resources():
    aws = cloud_v3.CloudProviderRegistry.get_factory("aws")
    first, second = aws.create_compute(), aws.create_compute()
    first.launch("t3.micro")
    assert second.get_status() == "STOPPED"
